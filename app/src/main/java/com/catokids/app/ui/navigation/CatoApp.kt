package com.catokids.app.ui.navigation

import androidx.compose.animation.core.tween
import androidx.compose.animation.fadeIn
import androidx.compose.animation.fadeOut
import androidx.compose.animation.scaleIn
import androidx.compose.animation.scaleOut
import androidx.compose.animation.slideInHorizontally
import androidx.compose.animation.slideOutHorizontally
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.runtime.*
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.lifecycle.viewmodel.compose.viewModel
import androidx.navigation.NavHostController
import androidx.navigation.NavType
import androidx.navigation.compose.NavHost
import androidx.navigation.compose.composable
import androidx.navigation.compose.rememberNavController
import androidx.navigation.navArgument
import com.catokids.app.core.AppContainer
import com.catokids.app.data.curriculum.CatoCurriculum
import com.catokids.app.data.model.AssignmentSubmission
import com.catokids.app.data.model.CUSTOM_GAME_LESSON_PREFIX
import com.catokids.app.data.model.Grade
import kotlinx.coroutines.flow.first
import com.catokids.app.data.model.Role
import com.catokids.app.data.model.SubjectId
import com.catokids.app.data.model.TapEffectType
import com.catokids.app.ui.auth.*
import com.catokids.app.ui.components.TapBurst
import com.catokids.app.ui.components.TapEffectBursts
import com.catokids.app.ui.components.tapEffectDetector
import com.catokids.app.ui.creator.*
import com.catokids.app.ui.dashboard.*
import com.catokids.app.ui.games.GameHostScreen
import com.catokids.app.ui.games.GameResultScreen
import com.catokids.app.ui.games.GameViewModel
import com.catokids.app.ui.games.ToyBoxGameScreen
import com.catokids.app.ui.games.ToyBoxViewModel
import com.catokids.app.ui.student.*
import kotlinx.coroutines.launch

@Composable
fun CatoApp(container: AppContainer, debugOpenLesson: String? = null) {
    val nav = rememberNavController()
    // Debug-only shortcut (see MainActivity): open one lesson once the app is ready.
    if (debugOpenLesson != null) {
        androidx.compose.runtime.LaunchedEffect(debugOpenLesson) {
            // Wait for the student home, however long the splash takes, then open the lesson.
            nav.currentBackStackEntryFlow.first { it.destination.route == Routes.STUDENT_HOME }
            kotlinx.coroutines.delay(400)
            runCatching { nav.navigate(Routes.lesson(debugOpenLesson)) }
        }
    }
    val authVm: AuthViewModel = viewModel(factory = AuthViewModel.factory(container))
    val authState by authVm.state.collectAsState()
    val isDemo by container.auth.isDemo.collectAsState()
    val scope = rememberCoroutineScope()

    // Hoisted so both the character/shop screens and the tap-effect overlay (drawn over
    // every screen a student sees) share one wallet and one equipped-effect source of truth.
    val avatarVm: AvatarViewModel = viewModel(factory = AvatarViewModel.factory(container))
    val avatarState by avatarVm.state.collectAsState()

    val soundOn by container.preferences.soundOn.collectAsState(initial = true)
    LaunchedEffect(soundOn) {
        // Let the first frame (the splash) draw before the speech engine binds its service.
        androidx.compose.runtime.withFrameNanos { }
        container.speech.setEnabled(soundOn)
        // Usually already built in the background by AppContainer.warmUp().
        val sounds = kotlinx.coroutines.withContext(kotlinx.coroutines.Dispatchers.Default) { container.sounds }
        sounds.setEnabled(soundOn)
    }

    // Route to the right home whenever the signed-in role changes.
    LaunchedEffect(authState.profile?.id, authState.profile?.role, authState.restored) {
        if (!authState.restored) return@LaunchedEffect
        val profile = authState.profile
        val target = when (profile?.role) {
            Role.STUDENT -> Routes.STUDENT_HOME
            Role.TEACHER -> Routes.TEACHER_HOME
            Role.PARENT  -> Routes.PARENT_HOME
            Role.ADMIN   -> Routes.ADMIN_HOME
            Role.SCHOOL  -> Routes.SCHOOL_HOME
            null         -> Routes.ROLE
        }
        val current = nav.currentDestination?.route
        if (current == Routes.SPLASH) return@LaunchedEffect
        if (profile == null && current != null && current.startsWith("student")) {
            nav.navigateTop(Routes.ROLE)
        } else if (profile != null && current in setOf(Routes.ROLE, Routes.LOGIN, Routes.REGISTER, Routes.FORGOT, null)) {
            nav.navigateTop(target)
        }
    }

    // Hoisted here (not inside the tap-effect components themselves) so the raw touch
    // detector and the burst drawing can live on two different nodes — see the doc
    // comment on Modifier.tapEffectDetector for why that split matters for touch safety.
    var tapBursts by remember { mutableStateOf(listOf<TapBurst>()) }
    var tapBurstCounter by remember { mutableStateOf(0L) }
    val tapEffectType = if (authState.profile?.role == Role.STUDENT) {
        TapEffectType.fromKey(avatarState.config.tapEffect)
    } else {
        TapEffectType.NONE
    }

    Box(
        Modifier
            .fillMaxSize()
            // Attached to this Box, the ancestor of every screen and every button in the
            // app — never to a separate overlay on top of it. See the doc comment on
            // tapEffectDetector: because it only observes (Initial pass, never consumes),
            // every button underneath is guaranteed to see a completely untouched event.
            .tapEffectDetector(tapEffectType) { position ->
                tapBurstCounter += 1
                tapBursts = (tapBursts + TapBurst(tapBurstCounter, position)).takeLast(6)
            },
    ) {
        NavHost(
            navController = nav,
            startDestination = Routes.SPLASH,
            // Going deeper slides in from the right and pushes the old screen back;
            // coming back reverses it, so the child always feels which way they moved.
            enterTransition = { fadeIn(tween(240)) + slideInHorizontally(tween(320)) { it / 7 } },
            exitTransition = { fadeOut(tween(160)) + scaleOut(tween(280), targetScale = 0.96f) },
            popEnterTransition = { fadeIn(tween(240)) + scaleIn(tween(320), initialScale = 0.96f) },
            popExitTransition = { fadeOut(tween(160)) + slideOutHorizontally(tween(280)) { it / 7 } },
        ) {

            composable(Routes.SPLASH) {
                SplashScreen(ready = authState.restored, onFinished = {
                    val profile = authState.profile
                    val target = when (profile?.role) {
                        Role.STUDENT -> Routes.STUDENT_HOME
                        Role.TEACHER -> Routes.TEACHER_HOME
                        Role.PARENT  -> Routes.PARENT_HOME
                        Role.ADMIN   -> Routes.ADMIN_HOME
                        Role.SCHOOL  -> Routes.SCHOOL_HOME
                        null         -> Routes.ROLE
                    }
                    nav.navigateTop(target)
                })
            }

            // ---------------- auth ----------------

            composable(Routes.ROLE) {
                RoleSelectScreen(
                    backendConfigured = authVm.backendConfigured,
                    onPick = { role -> authVm.clearMessages(); nav.navigate(Routes.login(role.wire)) },
                    onExplore = { role -> authVm.exploreOffline(role, if (role == Role.STUDENT) Grade.PREKG else Grade.LKG) },
                )
            }

            composable(
                Routes.LOGIN,
                arguments = listOf(navArgument("role") { type = NavType.StringType }),
            ) { entry ->
                val role = Role.fromWire(entry.arguments?.getString("role"))
                LoginScreen(
                    role = role,
                    state = authState,
                    onSignIn = { e, p -> authVm.signIn(e, p) },
                    onRegister = { authVm.clearMessages(); nav.navigate(Routes.register(role.wire)) },
                    onForgot = { authVm.clearMessages(); nav.navigate(Routes.FORGOT) },
                    onBack = { nav.popBackStack() },
                    onExplore = { authVm.exploreOffline(role, if (role == Role.STUDENT) Grade.PREKG else null) },
                )
            }

            composable(
                Routes.REGISTER,
                arguments = listOf(navArgument("role") { type = NavType.StringType }),
            ) { entry ->
                val role = Role.fromWire(entry.arguments?.getString("role"))
                RegisterScreen(
                    role = role,
                    state = authState,
                    onRegister = { name, email, pass, confirm, grade, phone ->
                        authVm.register(name, email, pass, confirm, role, grade, phone)
                    },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.FORGOT) {
                ForgotPasswordScreen(
                    state = authState,
                    onSend = { authVm.sendReset(it) },
                    onBack = { nav.popBackStack() },
                )
            }

            // ---------------- student ----------------

            composable(Routes.STUDENT_HOME) {
                val vm: StudentViewModel = viewModel(factory = StudentViewModel.factory(container))
                val s by vm.state.collectAsState()
                StudentHomeScreen(
                    state = s,
                    onOpenSubject = { nav.navigate(Routes.subject(it.name)) },
                    onOpenLesson = { nav.navigate(Routes.lesson(it.id)) },
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                    onOpenRewards = { nav.navigate(Routes.REWARDS) },
                    onChangeGrade = { vm.setGrade(it) },
                    onOpenAssignments = { nav.navigate(Routes.STUDENT_ASSIGNMENTS) },
                    onOpenCharacter = { nav.navigate(Routes.CHARACTER_CREATOR) },
                    onOpenShop = { nav.navigate(Routes.SHOP) },
                    onOpenToyBox = { nav.navigate(Routes.TOY_BOX) },
                )
            }

            composable(
                Routes.SUBJECT,
                arguments = listOf(navArgument("subject") { type = NavType.StringType }),
            ) { entry ->
                val vm: StudentViewModel = viewModel(factory = StudentViewModel.factory(container))
                val s by vm.state.collectAsState()
                val subject = runCatching {
                    SubjectId.valueOf(entry.arguments?.getString("subject") ?: "")
                }.getOrDefault(SubjectId.LETTER_LAND)
                SubjectScreen(
                    subject = subject,
                    lessons = CatoCurriculum.forGradeAndSubject(s.grade, subject),
                    state = s,
                    onOpenLesson = { nav.navigate(Routes.lesson(it.id)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.REWARDS) {
                val vm: StudentViewModel = viewModel(factory = StudentViewModel.factory(container))
                val s by vm.state.collectAsState()
                RewardsScreen(state = s, onBack = { nav.popBackStack() })
            }

            // ---------------- games ----------------

            composable(
                Routes.LESSON,
                arguments = listOf(navArgument("lessonId") { type = NavType.StringType }),
            ) { entry ->
                val lessonId = entry.arguments?.getString("lessonId").orEmpty()
                val engineLesson = CatoCurriculum.lesson(lessonId)?.takeIf { it.grade == Grade.LKG && it.content.rounds.all { r -> r.lkg != null } }
                if (engineLesson != null) {
                    com.catokids.app.game.GodotLessonLauncher(
                        lesson = engineLesson,
                        container = container,
                        onFinished = { result ->
                            nav.navigate(Routes.result(lessonId, result.score, result.correct, result.total, result.stars, result.seconds)) {
                                popUpTo(Routes.LESSON) { inclusive = true }
                            }
                        },
                        onExit = { nav.popBackStack() },
                    )
                    return@composable
                }
                val vm: GameViewModel = viewModel(
                    key = "game-$lessonId",
                    factory = GameViewModel.factory(container, lessonId),
                )
                val s by vm.state.collectAsState()

                LaunchedEffect(s.finished) {
                    if (s.finished) {
                        nav.navigate(
                            Routes.result(lessonId, s.score, if (s.lesson?.grade == Grade.PREKG) s.firstTry else s.correct, s.totalRounds, s.stars, s.elapsedSeconds)
                        ) { popUpTo(Routes.LESSON) { inclusive = true } }
                    }
                }

                GameHostScreen(
                    state = s,
                    onSubmit = vm::submit,
                    onNext = vm::next,
                    onRetry = vm::retryRound,
                    onSpeak = vm::speakCurrentPrompt,
                    onTap = vm::tapSound,
                    onExit = { nav.popBackStack() },
                    onSay = { vm.speak(it) },
                    onMiss = vm::miss,
                )
            }

            composable(
                Routes.RESULT,
                arguments = listOf(
                    navArgument("lessonId") { type = NavType.StringType },
                    navArgument("score")   { type = NavType.IntType },
                    navArgument("correct") { type = NavType.IntType },
                    navArgument("total")   { type = NavType.IntType },
                    navArgument("stars")   { type = NavType.IntType },
                    navArgument("seconds") { type = NavType.IntType },
                ),
            ) { entry ->
                val args = entry.arguments
                val lessonId = args?.getString("lessonId").orEmpty()
                GameResultScreen(
                    lessonTitle = CatoCurriculum.lesson(lessonId)?.title ?: "Lesson",
                    score = args?.getInt("score") ?: 0,
                    correct = args?.getInt("correct") ?: 0,
                    total = args?.getInt("total") ?: 0,
                    stars = args?.getInt("stars") ?: 0,
                    seconds = args?.getInt("seconds") ?: 0,
                    onPlayAgain = {
                        nav.navigate(Routes.lesson(lessonId)) {
                            popUpTo(Routes.RESULT) { inclusive = true }
                        }
                    },
                    onKeepLearning = {
                        // Carry on with the next lesson in the same book; home after the last one.
                        val next = CatoCurriculum.lesson(lessonId)?.let { done ->
                            val book = CatoCurriculum.forGradeAndSubject(done.grade, done.subject)
                            book.getOrNull(book.indexOfFirst { it.id == done.id } + 1)
                        }
                        if (next != null) nav.navigate(Routes.lesson(next.id)) {
                            popUpTo(Routes.RESULT) { inclusive = true }
                        } else nav.navigateTop(Routes.STUDENT_HOME)
                    },
                    crafts = CatoCurriculum.lesson(lessonId)?.content?.crafts.orEmpty(),
                    playful = CatoCurriculum.lesson(lessonId)?.grade == com.catokids.app.data.model.Grade.PREKG,
                )
            }

            // ---------------- grown-ups ----------------

            composable(Routes.TEACHER_HOME) {
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
                val s by vm.state.collectAsState()
                TeacherHomeScreen(
                    state = s,
                    onOpenClass = { nav.navigate(Routes.classDetail(it)) },
                    onOpenStudent = { nav.navigate(Routes.studentReport(it)) },
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                    onOpenCreator = { nav.navigate(Routes.CREATOR_HUB) },
                )
            }

            composable(
                Routes.CLASS_DETAIL,
                arguments = listOf(navArgument("classId") { type = NavType.StringType }),
            ) { entry ->
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
                val s by vm.state.collectAsState()
                val classId = entry.arguments?.getString("classId").orEmpty()
                ClassDetailScreen(
                    className = s.classes.firstOrNull { it.id == classId }?.name ?: "Class",
                    students = vm.studentsIn(classId),
                    onOpenStudent = { nav.navigate(Routes.studentReport(it)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                Routes.STUDENT_REPORT,
                arguments = listOf(navArgument("studentId") { type = NavType.StringType }),
            ) { entry ->
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
                val studentId = entry.arguments?.getString("studentId").orEmpty()
                val student = vm.student(studentId)
                StudentReportScreen(
                    student = student,
                    breakdown = student?.let { vm.subjectBreakdownFor(it) } ?: emptyMap(),
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.PARENT_HOME) {
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
                val s by vm.state.collectAsState()
                ParentHomeScreen(
                    state = s,
                    onOpenChild = { nav.navigate(Routes.studentReport(it)) },
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                )
            }

            composable(Routes.SCHOOL_HOME) {
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
                val s by vm.state.collectAsState()
                SchoolHomeScreen(
                    state = s,
                    onOpenClass = { nav.navigate(Routes.classDetail(it)) },
                    onOpenStudent = { nav.navigate(Routes.studentReport(it)) },
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                    onOpenCreator = { nav.navigate(Routes.CREATOR_HUB) },
                )
            }

            composable(Routes.ADMIN_HOME) {
                val vm: DashboardViewModel = viewModel(factory = DashboardViewModel.factory(container))
                val s by vm.state.collectAsState()
                AdminHomeScreen(
                    state = s,
                    onOpenStudent = { nav.navigate(Routes.studentReport(it)) },
                    onOpenProfile = { nav.navigate(Routes.PROFILE) },
                    onOpenCreator = { nav.navigate(Routes.CREATOR_HUB) },
                )
            }

            // ---------------- profile ----------------

            composable(Routes.PROFILE) {
                ProfileScreen(
                    profile = authState.profile,
                    isDemo = isDemo,
                    soundOn = soundOn,
                    onSoundChange = { on -> scope.launch { container.preferences.setSound(on) } },
                    onSave = { name, phone, grade ->
                        scope.launch { container.auth.updateProfile(name, phone, grade) }
                    },
                    onSignOut = {
                        authVm.signOut()
                        nav.navigateTop(Routes.ROLE)
                    },
                    onBack = { nav.popBackStack() },
                )
            }

            // ---------------- creator tools (teacher / school / admin only) ----------------

            composable(Routes.CREATOR_HUB) {
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                LaunchedEffect(Unit) { vm.refresh() }
                CreatorHubScreen(
                    state = s,
                    onCreateHomework = { nav.navigate(Routes.CREATOR_HOMEWORK) },
                    onCreateActivity = { nav.navigate(Routes.CREATOR_ACTIVITY) },
                    onCreateCourse = { nav.navigate(Routes.CREATOR_COURSE) },
                    onCreateGame = { nav.navigate(Routes.CREATOR_GAME) },
                    onOpenResources = { nav.navigate(Routes.CREATOR_RESOURCES) },
                    onOpenSubmissions = { nav.navigate(Routes.creatorSubmissions(it)) },
                    onAssign = { assignment -> scope.launch { vm.assign(assignment) } },
                    onDeleteGame = { vm.deleteGame(it) },
                    onDeleteCourse = { vm.deleteCourse(it) },
                    onDeleteActivity = { vm.deleteActivity(it) },
                    onDeleteAssignment = { vm.deleteAssignment(it) },
                    onTogglePublishGame = { vm.togglePublishGame(it) },
                    onTogglePublishCourse = { vm.togglePublishCourse(it) },
                    onTogglePublishActivity = { vm.togglePublishActivity(it) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CREATOR_HOMEWORK) {
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                HomeworkComposerScreen(
                    classes = s.classes,
                    games = s.games,
                    profileId = s.profile?.id,
                    onSave = { assignment -> scope.launch { vm.assign(assignment); nav.popBackStack() } },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CREATOR_ACTIVITY) {
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                ActivityComposerScreen(
                    profileId = s.profile?.id,
                    schoolId = s.profile?.schoolId,
                    onSave = { activity -> scope.launch { vm.saveActivity(activity); nav.popBackStack() } },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CREATOR_COURSE) {
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                ExtraCourseComposerScreen(
                    profileId = s.profile?.id,
                    schoolId = s.profile?.schoolId,
                    onSave = { course -> scope.launch { vm.saveCourse(course); nav.popBackStack() } },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CREATOR_GAME) {
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                GameBuilderScreen(
                    profileId = s.profile?.id,
                    schoolId = s.profile?.schoolId,
                    onSave = { game -> scope.launch { vm.saveGame(game); nav.popBackStack() } },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CREATOR_RESOURCES) {
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                LaunchedEffect(Unit) { vm.refresh() }
                TeacherResourcesScreen(
                    state = s,
                    onAssign = { assignment -> scope.launch { vm.assign(assignment) } },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                Routes.CREATOR_SUBMISSIONS,
                arguments = listOf(navArgument("assignmentId") { type = NavType.StringType }),
            ) { entry ->
                val vm: CreatorViewModel = viewModel(factory = CreatorViewModel.factory(container))
                val s by vm.state.collectAsState()
                val assignmentId = entry.arguments?.getString("assignmentId").orEmpty()
                val assignment = s.assignedWork.firstOrNull { it.id == assignmentId }
                var submissions by remember { mutableStateOf<List<AssignmentSubmission>>(emptyList()) }
                var loadingSubs by remember { mutableStateOf(true) }
                LaunchedEffect(assignmentId, s.loading) {
                    if (!s.loading) {
                        loadingSubs = true
                        submissions = vm.submissionsFor(assignmentId)
                        loadingSubs = false
                    }
                }
                SubmissionsReviewScreen(
                    assignmentTitle = assignment?.displayTitle ?: "Submissions",
                    submissions = submissions,
                    loading = loadingSubs,
                    onReview = { submission, status, score, feedback ->
                        scope.launch {
                            vm.review(submission.id, status, score, feedback)
                            submissions = vm.submissionsFor(assignmentId)
                        }
                    },
                    onBack = { nav.popBackStack() },
                )
            }

            // ---------------- student: assignments, character, shop ----------------

            composable(Routes.STUDENT_ASSIGNMENTS) {
                val vm: AssignmentsViewModel = viewModel(factory = AssignmentsViewModel.factory(container))
                val s by vm.state.collectAsState()
                LaunchedEffect(Unit) { vm.refresh() }
                AssignmentsScreen(
                    state = s,
                    onOpen = { nav.navigate(Routes.assignmentDetail(it)) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(
                Routes.ASSIGNMENT_DETAIL,
                arguments = listOf(navArgument("assignmentId") { type = NavType.StringType }),
            ) { entry ->
                val vm: AssignmentsViewModel = viewModel(factory = AssignmentsViewModel.factory(container))
                val s by vm.state.collectAsState()
                val assignmentId = entry.arguments?.getString("assignmentId").orEmpty()
                val item = vm.find(assignmentId)
                AssignmentDetailScreen(
                    item = item,
                    onPlayGame = { gameId -> nav.navigate(Routes.lesson("$CUSTOM_GAME_LESSON_PREFIX$gameId")) },
                    onOpenLesson = { nav.navigate(Routes.lesson(it)) },
                    onSubmit = { answer -> scope.launch { vm.submit(assignmentId, answer) } },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.CHARACTER_CREATOR) {
                CharacterCreatorScreen(
                    state = avatarState,
                    onEquip = { avatarVm.equip(it) },
                    onUnequip = { avatarVm.unequip(it) },
                    onOpenShop = { nav.navigate(Routes.SHOP) },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.SHOP) {
                ShopScreen(
                    state = avatarState,
                    onBuy = { avatarVm.purchase(it) },
                    onMessageShown = { avatarVm.clearMessage() },
                    onBack = { nav.popBackStack() },
                )
            }

            composable(Routes.TOY_BOX) {
                val vm: ToyBoxViewModel = viewModel(factory = ToyBoxViewModel.factory(container))
                val s by vm.state.collectAsState()
                ToyBoxGameScreen(
                    state = s,
                    onStart = vm::start,
                    onChoose = vm::choose,
                    onWrongFeedbackShown = vm::clearWrongFeedback,
                    onNextRound = vm::nextRound,
                    onOpenChest = vm::openChest,
                    onLaunchRocket = vm::launchRocket,
                    onPlayAgain = vm::playAgain,
                    onExit = { nav.popBackStack() },
                )
            }
        }

        // Pure drawing, no pointerInput of its own — stacking this on top can never
        // intercept a touch, regardless of z-order.
        TapEffectBursts(
            bursts = tapBursts,
            effectType = tapEffectType,
            onBurstDone = { id -> tapBursts = tapBursts.filterNot { it.id == id } },
            modifier = Modifier.fillMaxSize(),
        )
    }
}

/** Navigate and clear the back stack so Back never returns to a signed-out screen. */
private fun NavHostController.navigateTop(route: String) {
    navigate(route) {
        popUpTo(graph.startDestinationId) { inclusive = true }
        launchSingleTop = true
    }
}
