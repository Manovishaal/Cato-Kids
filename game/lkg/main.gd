extends Node2D
## Owns the engine session. Android owns identities, storage, rewards and navigation.
const World = preload("res://world.gd")
var bridge
var lesson = {}
var round_index = 0
var misses = 0
var first_try = 0
var round_misses = 0
var started = 0
var world
var busy = false
var finished = false
var clock = 0.0
var font: Font
var art = {}
var textures = {}
var sparkles = []
var audio: AudioStreamPlayer
var session = ""
var paused_game = false
var sound_enabled = true
var args = {}

func _ready():
	process_mode = Node.PROCESS_MODE_ALWAYS
	font = load("res://art/nunito.ttf")
	art = JSON.parse_string(FileAccess.get_file_as_string("res://art/catalog.json"))
	for arg in OS.get_cmdline_user_args():
		if "=" in arg: args[arg.get_slice("=", 0).trim_prefix("--")] = arg.get_slice("=", 1)
	if Engine.has_singleton("CatoGame"):
		bridge = Engine.get_singleton("CatoGame")
		lesson = JSON.parse_string(bridge.lesson_json())
		sound_enabled = bridge.sound_enabled()
		session = bridge.session_id()
	else:
		var fixtures = JSON.parse_string(FileAccess.get_file_as_string("res://dev/lessons.json"))
		if fixtures is Array:
			for entry in fixtures:
				if entry.id == args.get("lesson", "lkg_number_land_numbers_1_5"): lesson = entry
	if not lesson.has("content") or lesson.content.rounds.is_empty():
		push_error("A valid LKG lesson must be provided by the host.")
		if bridge: bridge.exit_game()
		return
	audio = AudioStreamPlayer.new()
	audio.volume_db = -10 if sound_enabled else -80
	add_child(audio)
	get_viewport().size_changed.connect(_fit_wide_screen)
	_fit_wide_screen()
	started = Time.get_ticks_msec()
	_restore_checkpoint()
	_start_round()
	print("CATO_GAME_READY ", lesson.id, " rounds=", lesson.content.rounds.size())
	if args.has("capture"):
		await get_tree().create_timer(2.0).timeout
		await RenderingServer.frame_post_draw
		get_viewport().get_texture().get_image().save_png(args.capture)
		get_tree().quit()

## Wide phones get a wider viewport (stretch aspect "expand"). Keep the 1280-wide play
## field centred; scenery is drawn past both edges so there are no empty bars.
func _fit_wide_screen():
	var extra = maxf(0.0, get_viewport().get_visible_rect().size.x - 1280.0)
	get_viewport().canvas_transform = Transform2D(0, Vector2(extra / 2.0, 0))

## Same rule as the Android host (engineResult), so the end card shows the stars that are saved.
func earned_stars() -> int:
	var total = maxi(1, lesson.get("content", {}).get("rounds", []).size())
	var score = (total * 4 - clampi(misses, 0, total * 2)) * 25 / total
	return 3 if score >= 90 else (2 if score >= 70 else 1)

func texture_for(key: String):
	key = key.replace("️", "").replace("︎", "")
	if not art.has(key): return null
	if not textures.has(key): textures[key] = load(art[key])
	return textures[key]

func _start_round():
	if world: world.queue_free()
	world = World.new()
	world.z_index = -5
	world.process_mode = Node.PROCESS_MODE_PAUSABLE
	world.game = self
	world.round_data = lesson.content.rounds[round_index]
	add_child(world)
	move_child(world, 0)
	busy = false
	round_misses = 0
	_save_checkpoint()
	get_tree().create_timer(.55).timeout.connect(func():
		if is_instance_valid(world): say(world.voice_instruction()))

func say(text: String):
	if bridge and sound_enabled: bridge.speak(text)

func play_sound(name: String):
	if not is_instance_valid(audio): return
	audio.stream = load("res://audio/" + name + ".wav")
	audio.play()

func miss(point = Vector2(640, 330)):
	if busy: return
	misses += 1
	round_misses += 1
	burst(point, Color("ffffff"), 8)
	_save_checkpoint()

func win_round():
	if busy: return
	busy = true
	if round_misses == 0: first_try += 1
	play_sound("cheer")
	burst(Vector2(640, 300), Color("ffce62"), 55)
	say(["You did it!", "Wonderful!", "Great playing!", "Hooray!"][round_index % 4])
	await get_tree().create_timer(1.65, false).timeout
	if round_index + 1 < lesson.content.rounds.size():
		round_index += 1
		_start_round()
	else:
		finished = true
		if not session.is_empty(): DirAccess.remove_absolute("user://" + session + ".json")
		print("CATO_LESSON_COMPLETE ", lesson.id, " first_try=", first_try, " misses=", misses)
		burst(Vector2(640, 260), Color("ffbe55"), 100)

func _process(delta):
	clock += delta
	for particle in sparkles:
		particle.p += particle.v * delta
		particle.v.y += 360 * delta
		particle.life -= delta
	sparkles = sparkles.filter(func(p): return p.life > 0)
	queue_redraw()

func burst(point: Vector2, color: Color, amount: int):
	for i in range(amount):
		sparkles.append({"p": point, "v": Vector2(randf_range(-220, 220), randf_range(-330, -70)), "life": randf_range(.5, 1.5), "c": color if i % 3 else Color("79ccb6")})

func _unhandled_input(event):
	if event is InputEventMouseButton and event.button_index == MOUSE_BUTTON_LEFT:
		var point = get_global_mouse_position()
		if event.pressed:
			if finished:
				if Rect2(450, 465, 380, 90).has_point(point): _return_to_books()
				return
			if point.y < 90:
				if point.x < 90: paused_game = not paused_game; get_tree().paused = paused_game
				elif point.x < 180: say(world.voice_instruction())
				return
			if paused_game:
				if Rect2(450, 330, 380, 85).has_point(point): paused_game = false; get_tree().paused = false
				elif Rect2(450, 435, 380, 85).has_point(point):
					if bridge: bridge.exit_game()
					else: get_tree().quit()
				return
			if not busy: world.press(point)
		else:
			if not busy and not paused_game: world.release(point)
	elif event is InputEventMouseMotion and Input.is_mouse_button_pressed(MOUSE_BUTTON_LEFT):
		if not busy and not paused_game: world.drag(get_global_mouse_position())

func _draw():
	if not font: return
	# Small HUD leaves the whole play field to the child.
	draw_style_box(_pill(Color("fffdf5")), Rect2(20, 16, 72, 64))
	draw_rect(Rect2(44, 36, 7, 24), Color("527c80"))
	draw_rect(Rect2(59, 36, 7, 24), Color("527c80"))
	draw_style_box(_pill(Color("fffdf5")), Rect2(105, 16, 72, 64))
	# Speaker: box, cone and two sound waves.
	var ink = Color("527c80")
	draw_rect(Rect2(121, 41, 9, 14), ink)
	draw_colored_polygon(PackedVector2Array([Vector2(129, 41), Vector2(143, 30), Vector2(143, 66), Vector2(129, 55)]), ink)
	draw_arc(Vector2(144, 48), 9, -.85, .85, 10, ink, 3, true)
	draw_arc(Vector2(144, 48), 16, -.85, .85, 14, ink, 3, true)
	text(lesson.get("title", "Little adventure"), Vector2(205, 46), 24, Color("335968"))
	# The task in words too, for the grown-up playing alongside (the voice says it aloud).
	if is_instance_valid(world) and not finished:
		var task_text = str(world.round_data.get("prompt", ""))
		var size_task = 21
		while size_task > 14 and font.get_string_size(task_text, HORIZONTAL_ALIGNMENT_LEFT, -1, size_task).x > 800: size_task -= 1
		text(task_text, Vector2(205, 76), size_task, Color("4f7a74"))
	var count = lesson.get("content", {}).get("rounds", []).size()
	var visible = mini(count, 12)
	for i in range(visible):
		var x = 1240 - (visible - i) * 18
		draw_circle(Vector2(x, 48), 5, Color("f4b654") if float(i) / visible <= float(round_index) / maxi(count, 1) else Color("ffffff"))
	for particle in sparkles:
		draw_circle(particle.p, 4 + particle.life * 2, Color(particle.c, minf(1, particle.life)))
	if busy and not finished:
		draw_style_box(_pill(Color("fff8da")), Rect2(482, 105, 316, 65))
		text("Lovely playing!", Vector2(514, 149), 30, Color("5a8567"))
	if paused_game or finished:
		draw_rect(Rect2(-400, 0, 2080, 720), Color(.08, .25, .28, .5))
		draw_style_box(_pill(Color("fffaf0")), Rect2(380, 170, 520, 420))
		if finished:
			text("Adventure complete!", Vector2(423, 250), 35, Color("3d7568"))
			var stars = earned_stars()
			for i in range(3): _star(Vector2(520 + i * 120, 350), 43, Color("f7be42") if i < stars else Color("e6ded0"))
			draw_style_box(_pill(Color("55af90")), Rect2(450, 465, 380, 90))
			text("Back to my books", Vector2(478, 523), 31, Color.WHITE)
		else:
			text("Take a little break", Vector2(434, 257), 33, Color("3d7568"))
			draw_style_box(_pill(Color("55af90")), Rect2(450, 330, 380, 85))
			text("Keep playing", Vector2(524, 385), 30, Color.WHITE)
			draw_style_box(_pill(Color("f4c783")), Rect2(450, 435, 380, 85))
			text("Back to books", Vector2(518, 490), 30, Color("705b4c"))

func text(value: String, at: Vector2, size: int, color: Color):
	draw_string(font, at, value, HORIZONTAL_ALIGNMENT_LEFT, -1, size, color)

func _pill(color: Color):
	var style = StyleBoxFlat.new()
	style.bg_color = color
	style.set_corner_radius_all(25)
	return style

func _star(center_point: Vector2, radius: float, color: Color):
	var points = PackedVector2Array()
	for i in range(10):
		var angle = i * PI / 5 - PI / 2
		points.append(center_point + Vector2(cos(angle), sin(angle)) * radius * (1.0 if i % 2 == 0 else .45))
	draw_colored_polygon(points, color)

func _return_to_books():
	if bridge: bridge.finish_lesson(misses, first_try, int((Time.get_ticks_msec() - started) / 1000))
	else: get_tree().quit()

func _save_checkpoint():
	if session.is_empty(): return
	var file = FileAccess.open("user://" + session + ".json", FileAccess.WRITE)
	if file: file.store_string(JSON.stringify({"round": round_index, "misses": misses, "first_try": first_try}))

func _restore_checkpoint():
	if session.is_empty() or not FileAccess.file_exists("user://" + session + ".json"): return
	var data = JSON.parse_string(FileAccess.get_file_as_string("user://" + session + ".json"))
	if data is Dictionary:
		round_index = clampi(int(data.get("round", 0)), 0, lesson.content.rounds.size() - 1)
		misses = maxi(0, int(data.get("misses", 0)))
		first_try = clampi(int(data.get("first_try", 0)), 0, round_index)

