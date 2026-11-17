extends SceneTree
## Runs the real scene input handlers against every authored workbook round.
const World = preload("res://world.gd")

class Session extends Node2D:
	var busy = false
	var wins = 0
	var misses = 0
	var art = {}
	var textures = {}
	func texture_for(key):
		key = key.replace("️", "").replace("︎", "")
		if not art.has(key): return null
		if not textures.has(key): textures[key] = load(art[key])
		return textures[key]
	func burst(_point, _colour, _amount): pass
	func play_sound(_name): pass
	func say(_text): pass
	func miss(_point = Vector2.ZERO): misses += 1
	func win_round():
		if not busy: wins += 1; busy = true

var total = 0
var errors = []
var coverage = {}

func _initialize(): call_deferred("run")

func run():
	var session = Session.new()
	session.art = JSON.parse_string(FileAccess.get_file_as_string("res://art/catalog.json"))
	root.add_child(session)
	var lessons = JSON.parse_string(FileAccess.get_file_as_string("res://dev/lessons.json"))
	for lesson in lessons:
		for round_data in lesson.content.rounds:
			session.busy = false; session.wins = 0; session.misses = 0
			var world = World.new()
			world.game = session; world.round_data = round_data
			session.add_child(world)
			world.set_process(false); world.set_physics_process(false)
			coverage[world.action] = true
			await solve(world)
			if session.wins != 1: errors.append(lesson.id + "/" + round_data.id + ": completion count " + str(session.wins))
			if session.misses != 0: errors.append(lesson.id + "/" + round_data.id + ": valid play counted as a miss")
			total += 1
			world.queue_free()
			await process_frame
	# A missed falling fruit must not fill all spawn slots and stall the next catch.
	var catch_round = lessons.filter(func(l): return l.id == "lkg_number_land_numbers_1_5")[0].content.rounds[0]
	session.busy = false; session.wins = 0
	var catch_world = World.new()
	catch_world.game = session; catch_world.round_data = catch_round
	session.add_child(catch_world)
	catch_world.set_process(false); catch_world.set_physics_process(false)
	catch_world._spawn_fruit()
	catch_world.fruits[0].position = Vector2(50, 600)
	catch_world._physics_process(.016)
	if not catch_world.fruits.is_empty(): errors.append("A missed fruit must free a spawn slot")
	catch_world.press(Vector2(640, 560))
	catch_world._process(2.0)
	if catch_world.fruits.is_empty(): errors.append("Catching must resume after a miss")
	else:
		if abs(catch_world.fruits[0].position.x - catch_world.basket_x) < 200: errors.append("Fruit should require actively moving the basket")
	catch_world.queue_free()
	await process_frame
	print("CATO_GODOT_TESTS rounds=", total, " lessons=", lessons.size(), " interactions=", coverage.size(), " failures=", errors.size())
	for error in errors: push_error(error)
	quit(0 if errors.is_empty() and coverage.size() == 16 else 1)

func solve(world):
	var task = world.task
	match world.action:
		"PICK", "HUNT":
			for piece in world.pieces:
				if piece.payload.get("correct", false) and not world.game.busy: world._piece_pressed(piece)
		"MEMORY":
			var done = {}
			for piece in world.pieces:
				if done.has(piece.label): continue
				var twins = world.pieces.filter(func(p): return p.label == piece.label)
				world._piece_pressed(twins[0]); world._piece_pressed(twins[1])
				await create_timer(.83).timeout
				done[piece.label] = true
		"CONNECT", "SORT":
			for piece in world.pieces:
				var home = world.homes.filter(func(h): return h.label == piece.payload.home)[0]
				world._piece_dropped(piece, home.at)
		"ORDER", "SENTENCE", "WORD", "PATH":
			for word in task.sequence:
				var candidates = world.pieces.filter(func(p): return p.payload.word == word and not p.completed)
				world._piece_pressed(candidates[0])
		"MAKE_SET":
			if world.target == 0:
				world.press(Vector2(640, 550)); world.drag(Vector2(180, 550)); world.release(Vector2(180, 550))
			else:
				for _i in range(world.target):
					world._spawn_fruit()
					var fruit = world.fruits[-1]
					fruit.position = Vector2(world.basket_x, 535)
					fruit.linear_velocity = Vector2(0, 100)
					world._physics_process(.016)
		"TENS":
			for _i in range(int(world.target / 10)):
				var crate = world.pieces.filter(func(p): return p.payload.ten and not p.completed)[0]
				world._piece_dropped(crate, world.homes[0].at)
			for _i in range(world.target % 10):
				var crate = world.pieces.filter(func(p): return not p.payload.ten and not p.completed)[0]
				world._piece_dropped(crate, world.homes[1].at)
		"TRACE":
			for point in world.trace_points:
				if not world.game.busy: world._trace(point)
		"CLOCK":
			var angle = world.target * TAU / 12 - PI / 2
			var p = Vector2(715, 350) + Vector2(cos(angle), sin(angle)) * 140
			world.press(p); world.release(p)
		"POSITION":
			var home = world.homes.filter(func(h): return h.label == task.rule)[0]
			world._piece_dropped(world.pieces[0], home.at)
		"COMPARE":
			var high = maxf(task.amount, task.otherAmount)
			world._piece_pressed(world.pieces.filter(func(p): return p.payload.value == high)[0])
		"COLOUR":
			world.paint = task.rule
			for y in range(170, 490, 18):
				for x in range(505, 825, 18):
					if not world.game.busy: world._paint(Vector2(x, y))
