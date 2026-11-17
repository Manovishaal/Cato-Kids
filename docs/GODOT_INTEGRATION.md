# Godot LKG games inside the Android app

LKG now launches Godot 4.5.2 through its Android AAR, inside the same installed app. The Compose LKG worksheet renderer has been removed. The four Canva books still supply the order of the 88 lessons and their 242 stages. Pre-KG and UKG keep their existing engines.

The Android project stays at `C:\Users\mdaya\AndroidStudioProjects\Cato-Kids-revamp`. Open that directory in Android Studio. Open `game/lkg/project.godot` in Godot 4.5.2 to edit or run the game worlds.

## What children play

- Move a basket to catch falling fruit simulated with `RigidBody2D`; missed fruit clears and play continues.
- Tip the basket to empty it for zero.
- Carry friends into tree houses, nests and sorting destinations.
- Uncover creatures hiding in bushes and reunite picture twins.
- Help Bunny hop along stepping stones and collect letters or sentence words.
- Load bundles of ten and loose cargo into train wagons.
- Guide a firefly over letter trails; touches must actually follow the glyph.
- Paint directly on an illustration; the paint shader clips brush strokes to the picture.
- Drag a clock hand on a clock tower and place a ball around a toy box.
- Pop floating picture bubbles and choose routes through differently sized structures.

These are 16 reusable interactions in 2D play worlds, adapted to the chapter content. They are not 88 separately designed commercial games. Instructions use the Android voice, while the scenes own touch input, animation, physics, sound, stage transitions and celebrations. There are no multiple-choice panels or manual answer-check buttons in the engine scenes.

## Android integration

`GodotGameActivity` runs landscape in the `:lkg_game` process. This follows Godot's one-engine-per-process restriction and lets a replay start a clean native engine. The existing app remains portrait.

`GodotLessonLauncher` uses the Android Activity Result API. The host supplies only the selected bundled lesson and the sound preference. The engine returns attempt statistics; Kotlin clamps those values, saves progress/rewards through the existing repository and opens the existing result screen. The game process does not receive account credentials. Back/exit returns without awarding completion.

The pack is `app/src/main/assets/lkg_game.pck`. Editable GDScript, the scene and the existing licensed artwork live under `game/lkg`. `verifyGodotPack` prevents Android Studio/CI from building a stale pack after game source changes. The current pack is included, so an ordinary Android build does not need the Godot editor installed.

## Editing and rebuilding

Use **Godot 4.5.2 stable**; the editor/export version must match `org.godotengine:godot:4.5.2.stable` in the Android dependencies.

```powershell
# From the Android project root, after editing .gd files:
python tools/build_godot.py --godot "C:\path\to\Godot_v4.5.2-stable_win64_console.exe"
.\gradlew.bat testDebugUnitTest assembleDebug

# After changing curriculum or tracing glyphs, refresh fixtures/trails first:
.\gradlew.bat testDebugUnitTest
python tools/prepare_godot.py
python tools/build_godot.py --godot "C:\path\to\Godot_v4.5.2-stable_win64_console.exe"

# Exercise the real gameplay handlers against all authored stages:
& "C:\path\to\Godot_v4.5.2-stable_win64_console.exe" --headless --path game/lkg --script tests/run_tests.gd
```

`prepare_godot.py` requires Pillow. Standalone fixtures under `game/lkg/dev` are for editor/testing and are excluded from the Android pack. Godot's `.godot` cache is ignored.

For a debug-only device preview without an account:

```powershell
adb shell am start -S -n com.catokids.app.debug/com.catokids.app.MainActivity --es godot_lesson lkg_number_land_time
```

Release builds ignore the preview extra. The normal app launches games from the student's book path and persists their results.

## Verification and limits

The Godot scene suite completes all 242 authored stages across all 88 lessons and all 16 interactions. It also checks missed-fruit recovery. Android unit tests cover engine result bounds, firefly trail coverage, JSON/curriculum integrity and the existing grades. A device integration test plays the clock game with real touch input, checks that completion reaches offline progress exactly once, then checks replay cancellation.

The graphics are original procedural 2D scenery plus the app's existing illustrations. This work does not introduce a 3D Unity-style character world, custom commercial character animation or a classroom usability study. Test on representative physical phones before publishing; adding a game runtime increases package size.

The only added lint suppression targets Godot's unused optional OBB downloader notification path. This app loads a bundled PCK and does not invoke that downloader or request notification permission.

Official references: [Godot Android embedding](https://docs.godotengine.org/en/4.5/tutorials/platform/android/android_library.html), [Godot 4.5.2 release](https://godotengine.org/download/archive/4.5.2-stable/). Godot is MIT licensed; see [license](godot/LICENSE.txt). Existing picture and font attributions remain in `THIRD_PARTY_NOTICES.md`.
