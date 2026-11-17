extends Node2D
## Sixteen interactions live in open play scenes, with Godot physics, objects and touch input.
const Piece = preload("res://game_piece.gd")
const Friend = preload("res://friend.gd")
const BASKET_MAX_X = 1100.0   # Bunny sits at the far right during the basket game.
var game
var round_data = {}
var task = {}
var action = ""
var pieces = []
var homes = []
var dragged
var selected
var buddy
var font: Font
var time = 0.0
var progress = 0
var target = 0
var pair_first
var memory_busy = false
var caught = 0
var basket_x = 640.0
var basket_drag = false
var basket_moved = false   # hides the "Slide the basket" hint once the child has tried it
var fruits = []
var fruit_timer = 0.8
var collection_started = false
var tens = 0
var ones = 0
var hand_hour = 12
var clock_drag = false
var paint = ""
var paint_marks = []
var paint_coverage = {}
var paint_image: Image
var hero_image: Image
var paint_texture: ImageTexture
var paint_required = 44
var wrong_paint = false
var trace_points = []
var trace_seen = {}
var guide = Vector2(500, 350)
var stroke_down = false
var colours = {"Red": Color("ed5a66"), "Blue": Color("52a1e7"), "Yellow": Color("ffdd68"), "Green": Color("65b982"), "Orange": Color("f5a356"), "Purple": Color("ad89d5"), "Pink": Color("efa7c9"), "Brown": Color("a67c58"), "Black": Color("40516a")}
var voice = ""

func _ready():
	font = load("res://art/nunito.ttf")
	task = round_data.lkg
	action = task.action
	target = int(task.get("amount", 0))
	var floor_body = StaticBody2D.new()
	floor_body.position = Vector2(640, 662)
	var shape = CollisionShape2D.new()
	var rect = RectangleShape2D.new()
	rect.size = Vector2(1400, 80)
	shape.shape = rect
	floor_body.add_child(shape)
	add_child(floor_body)
	buddy = Friend.new()
	add_child(buddy)
	match action:
		"PICK", "HUNT": _setup_pond()
		"MEMORY": _setup_memory()
		"CONNECT", "SORT": _setup_deliveries()
		"ORDER", "SENTENCE", "WORD", "PATH": _setup_trail()
		"MAKE_SET":
			# Bunny watches from the far right so the basket, its count and "Tip here" stay clear.
			buddy.position.x = 1215; buddy.destination.x = 1215
			caught = int(task.get("otherAmount", 0))
			voice = round_data.prompt + " Slide the basket to catch the falling fruit." if target > 0 else "Tip the basket to the left. Let all the fruit roll out."
		"TENS": _setup_train()
		"TRACE": _setup_trace()
		"CLOCK": voice = "The clock tower needs you! " + round_data.speak + " Drag the short hand."
		"POSITION": _setup_position()
		"COMPARE": _setup_compare()
		"COLOUR": _setup_paint()

func voice_instruction(): return voice if not voice.is_empty() else round_data.get("speak", round_data.prompt)

func add_piece(at: Vector2, label: String, emoji = "", skin = "bubble", radius = 53.0):
	var piece = Piece.new()
	piece.position = at
	piece.label = label
	piece.picture = emoji
	piece.token = str(pieces.size())
	piece.skin = skin
	piece.radius = radius
	piece.tint = [Color("fff2be"), Color("c8eeda"), Color("fbd4bf"), Color("c7e8f6"), Color("edd9f4")][pieces.size() % 5]
	piece.texture = game.texture_for(emoji if not emoji.is_empty() else label)
	if emoji.is_empty() and not label.is_empty() and label.unicode_at(0) > 0x2600:
		for i in range(label.length()):
			var pic = game.texture_for(label.substr(i, 1))
			if pic: piece.pile.append(pic)
	add_child(piece)
	piece.pressed.connect(_piece_pressed)
	piece.dropped.connect(_piece_dropped)
	pieces.append(piece)
	return piece

func _setup_pond():
	voice = round_data.prompt + " Pop the floating bubbles."
	var options = round_data.options.duplicate()
	_seeded_shuffle(options)
	for i in range(options.size()):
		var option = options[i]
		var p = add_piece(Vector2(260 + (i % 4) * 235, 265 + (i / 4) * 170), option.label, option.get("emoji", ""))
		p.payload = option
		p.float_amount = 16

func _setup_memory():
	voice = "Little friends are hiding in the bushes. Find two the same."
	var cards = round_data.options.duplicate()
	cards.append_array(round_data.options.duplicate())
	_seeded_shuffle(cards)
	for i in range(cards.size()):
		var card = cards[i]
		var p = add_piece(Vector2(300 + (i % 4) * 210, 265 + (i / 4) * 195), card.label, card.get("emoji", ""), "nest", 63)
		p.revealed = false
		p.payload = card

func _setup_deliveries():
	voice = round_data.prompt + " Carry a friend to its home. You can drag, or tap the friend and then its home."
	if action == "CONNECT":
		var pairs = round_data.pairs
		var order = range(pairs.size())
		_seeded_shuffle(order)
		for i in range(pairs.size()):
			var p = add_piece(Vector2(290, 210 + i * 112), pairs[i].left, pairs[i].get("emoji", ""), "fruit", 42)
			p.payload = {"home": pairs[i].right}
			p.draggable = true
			var index = order[i]
			homes.append({"label": pairs[index].right, "at": Vector2(950, 220 + i * 112), "count": 0})
	else:
		for i in range(round_data.buckets.size()):
			homes.append({"label": round_data.buckets[i], "at": Vector2(250 + i * 780.0 / maxf(1, round_data.buckets.size() - 1), 515), "count": 0})
		for i in range(round_data.items.size()):
			var item = round_data.items[i]
			var p = add_piece(Vector2(210 + i * 850.0 / maxf(1, round_data.items.size() - 1), 230), item.label, item.emoji, "fruit", 43)
			p.payload = {"home": item.bucket}
			p.draggable = true

func _setup_trail():
	voice = round_data.prompt + " Tap the stepping stones to help Bunny hop along."
	var order = range(task.sequence.size())
	_seeded_shuffle(order)
	for i in range(order.size()):
		var p = add_piece(Vector2(210 + i * 880.0 / maxf(1, order.size() - 1), 390 + (i % 2) * 75), str(task.sequence[order[i]]), "", "stone", 52)
		p.float_amount = 0
		p.payload = {"word": task.sequence[order[i]]}
		if action in ["WORD", "SENTENCE"]: p.skin = "balloon"; p.home.y -= 85

func _setup_train():
	voice = "The train needs " + str(target) + ". Load bundles of ten into the big wagon and loose ones into the small wagon."
	_new_crate(true)
	_new_crate(false)
	homes = [{"label": "Tens", "at": Vector2(730, 440), "count": 0}, {"label": "Ones", "at": Vector2(1020, 440), "count": 0}]

func _new_crate(ten: bool):
	var p = add_piece(Vector2(230, 285 if ten else 465), "10" if ten else "1", "", "crate", 49)
	p.payload = {"ten": ten}
	p.draggable = true
	p.float_amount = 0

func _setup_position():
	voice = round_data.prompt + " Carry the ball with your finger."
	var p = add_piece(Vector2(250, 420), "Ball", round_data.get("emoji", "⚽"), "fruit", 42)
	p.draggable = true
	p.float_amount = 0
	homes = [{"label": "on", "at": Vector2(880, 310)}, {"label": "in", "at": Vector2(880, 420)}, {"label": "under", "at": Vector2(880, 580)}]

func _setup_compare():
	voice = round_data.prompt + " Tap a bridge to send Bunny across."
	var values = [int(task.amount), int(task.otherAmount)]
	for i in range(2):
		var p = add_piece(Vector2(410 + i * 480, 360), "", round_data.get("emoji", ""), "fruit", 95)
		p.payload = {"value": values[i]}
		p.float_amount = 0
		if task.rule == "size":
			p.radius = 30 + values[i] * 22
		else:
			p.texture = null

func _setup_trace():
	voice = "Help the firefly follow the glowing trail. " + round_data.prompt
	var masks = JSON.parse_string(FileAccess.get_file_as_string("res://trace_masks.json"))
	for point in masks.get(round_data.glyph, []): trace_points.append(Vector2(point[0], point[1]) + Vector2(640, 350))
	if not trace_points.is_empty(): guide = trace_points[0]

func _process(delta):
	time += delta
	# Fruit starts falling by itself once the voice has explained, even if nobody touched yet.
	if action == "MAKE_SET" and not collection_started and time > 2.5: collection_started = true
	if action == "MAKE_SET" and target > 0 and collection_started and not game.busy:
		fruit_timer -= delta
		if fruit_timer <= 0 and fruits.size() < 4:
			_spawn_fruit()
			fruit_timer = 1.65
	queue_redraw()

func _physics_process(_delta):
	if action != "MAKE_SET" or target == 0 or game.busy: return
	for fruit in fruits.duplicate():
		if not is_instance_valid(fruit): fruits.erase(fruit); continue
		if fruit.position.y > 505 and fruit.position.y < 595 and abs(fruit.position.x - basket_x) < 83 and fruit.linear_velocity.y > 0:
			caught += 1
			fruits.erase(fruit)
			game.burst(fruit.position, Color("ffdf70"), 12)
			fruit.queue_free()
			game.play_sound("pop")
			game.say(str(caught))
			if caught == target: game.win_round(); return
		elif fruit.position.y > 590:
			fruits.erase(fruit)
			fruit.queue_free()

func _spawn_fruit():
	var fruit = RigidBody2D.new()
	fruit.position = Vector2(220 + randf() * 840, 190)
	# A parked basket must not finish the lesson on its own: invite a real catch.
	if absf(fruit.position.x - basket_x) < 210:
		fruit.position.x = 1030 if basket_x < 640 else 250
	fruit.linear_velocity = Vector2(randf_range(-20, 20), 10)
	var material = PhysicsMaterial.new()
	material.bounce = .65
	fruit.physics_material_override = material
	var collision = CollisionShape2D.new()
	var shape = CircleShape2D.new()
	shape.radius = 26
	collision.shape = shape
	fruit.add_child(collision)
	var texture = game.texture_for(round_data.get("emoji", "🍎"))
	if texture:
		var sprite = Sprite2D.new()
		sprite.texture = texture
		sprite.scale = Vector2.ONE * 62 / texture.get_width()
		fruit.add_child(sprite)
	add_child(fruit)
	fruits.append(fruit)

func press(point: Vector2):
	if action == "MAKE_SET":
		collection_started = true
		if point.y > 430: basket_drag = true; basket_x = clampf(point.x, 100, BASKET_MAX_X)
		elif target > 0 and fruits.size() < 4: _spawn_fruit()
		return
	if action == "CLOCK":
		if point.distance_to(Vector2(715, 350)) < 210: clock_drag = true; _move_hand(point)
		return
	if action == "TRACE": stroke_down = true; _trace(point); return
	if action == "COLOUR":
		if point.y > 565:
			var index = clampi(int((point.x - 130) / 115), 0, 8)
			paint = colours.keys()[index]
			wrong_paint = false
			game.say(paint)
		else: stroke_down = true; _paint(point)
		return
	if selected and action in ["CONNECT", "SORT", "TENS", "POSITION"]:
		for home in homes:
			if point.distance_to(home.at) < 100: _piece_dropped(selected, point); selected = null; return
	for p in pieces.duplicate():
		if is_instance_valid(p) and p.enabled and not p.completed and point.distance_to(p.position) < p.radius + 18:
			game.play_sound("step")
			if p.draggable:
				selected = p
				dragged = p
				p.touch_down(point)
				game.say(p.label)
			else: p.touch_down(point)
			return

func drag(point: Vector2):
	if dragged and is_instance_valid(dragged): dragged.drag_to(point)
	if basket_drag: basket_x = clampf(point.x, 100, BASKET_MAX_X); basket_moved = true
	if clock_drag: _move_hand(point)
	if stroke_down:
		if action == "TRACE": _trace(point)
		elif action == "COLOUR": _paint(point)

func release(point: Vector2):
	if dragged and is_instance_valid(dragged): dragged.touch_up(point); dragged = null
	if basket_drag and target == 0 and basket_x < 270:
		caught = 0
		game.burst(Vector2(basket_x, 510), Color("fff5ce"), 35)
		game.win_round()
	basket_drag = false
	if clock_drag:
		clock_drag = false
		if hand_hour == target: game.win_round()
		else: game.miss(point); game.say("Try moving the little hand to " + str(target) + ".")
	stroke_down = false

func _piece_pressed(p):
	if game.busy or memory_busy: return
	game.say(p.label)
	match action:
		"PICK", "HUNT":
			if p.payload.get("correct", false):
				p.collect(Vector2(1170, 110))
				game.burst(p.position, Color("fff0ac"), 22)
				progress += 1
				var required = 1 if action == "PICK" else round_data.options.filter(func(o): return o.get("correct", false)).size()
				if progress == required: game.win_round()
			else: _gentle_bounce(p)
		"MEMORY":
			if p.revealed: return
			p.revealed = true
			if not pair_first: pair_first = p
			else:
				memory_busy = true
				await get_tree().create_timer(.8).timeout
				if not is_instance_valid(pair_first): return
				if pair_first.label == p.label:
					pair_first.collect(Vector2(1120, 100)); p.collect(Vector2(1120, 100))
					progress += 1
					game.burst(p.position, Color("ffe7a8"), 22)
					if progress == round_data.options.size(): game.win_round()
				else:
					game.miss(p.position)
					# Leave a wrong pair face up a little longer so small children see both pictures.
					await get_tree().create_timer(.9).timeout
					if is_instance_valid(pair_first): pair_first.revealed = false
					if is_instance_valid(p): p.revealed = false
				pair_first = null; memory_busy = false
		"ORDER", "SENTENCE", "WORD", "PATH":
			if p.payload.word == task.sequence[progress]:
				buddy.hop_to(p.position)
				p.collect(Vector2(200 + progress * 115, 150))
				game.burst(p.position, Color("ffdda5"), 15)
				progress += 1
				if progress == task.sequence.size(): game.win_round()
			else: _gentle_bounce(p)
		"COMPARE":
			if p.payload.value == maxf(task.amount, task.otherAmount): buddy.hop_to(p.position); game.win_round()
			else: _gentle_bounce(p)

func _piece_dropped(p, point: Vector2):
	if not is_instance_valid(p) or game.busy: return
	var hit = null
	for home in homes:
		if point.distance_to(home.at) < 100: hit = home; break
	if hit == null: p.spring_home(); return
	if action in ["CONNECT", "SORT"]:
		if hit.label == p.payload.home:
			p.collect(hit.at); hit.count += 1; progress += 1; selected = null
			game.burst(hit.at, Color("ffdda5"), 18)
			if progress == (round_data.pairs.size() if action == "CONNECT" else round_data.items.size()): game.win_round()
		else: _gentle_bounce(p)
	elif action == "TENS":
		var ten = p.payload.ten
		var correct = (hit.label == "Tens" if ten else hit.label == "Ones")
		var room = (tens < target / 10 if ten else ones < target % 10)
		if correct and room:
			if ten: tens += 1
			else: ones += 1
			p.collect(hit.at); selected = null; _new_crate(ten)
			game.play_sound("pop")
			if tens * 10 + ones == target: game.win_round()
		else: _gentle_bounce(p)
	elif action == "POSITION":
		if hit.label == task.rule: p.collect(hit.at); game.win_round()
		else: _gentle_bounce(p)

func _gentle_bounce(p):
	game.miss(p.position)
	p.spring_home()
	game.say("Keep exploring. " + round_data.get("speak", round_data.prompt))

func _move_hand(point):
	var angle = (point - Vector2(715, 350)).angle() + PI / 2
	hand_hour = int(round(angle / TAU * 12)) % 12
	if hand_hour <= 0: hand_hour += 12

func _trace(point: Vector2):
	var touched = false
	for i in range(trace_points.size()):
		if point.distance_to(trace_points[i]) < 27: trace_seen[i] = true; touched = true
	if touched:
		guide = point
		if trace_seen.size() >= trace_points.size() * .66 and trace_points.size() > 0: game.win_round()

func _paint(point: Vector2):
	if paint.is_empty() or not Rect2(490, 155, 350, 350).has_point(point): return
	var uv = (point - Vector2(490, 155)) * 320 / 350
	var touched = false
	for y in range(maxi(0, int(uv.y) - 17), mini(320, int(uv.y) + 18)):
		for x in range(maxi(0, int(uv.x) - 17), mini(320, int(uv.x) + 18)):
			if Vector2(x, y).distance_to(uv) > 17 or hero_image.get_pixel(x, y).a < .2: continue
			paint_image.set_pixel(x, y, colours[paint])
			touched = true
			var cell = str(x / 12) + ":" + str(y / 12)
			if paint == task.rule: paint_coverage[cell] = true
			else: paint_coverage.erase(cell)
	if touched:
		paint_texture.update(paint_image)
		if paint == task.rule and paint_coverage.size() >= paint_required: game.win_round()
		elif paint != task.rule and not wrong_paint: wrong_paint = true; game.miss(point); game.say(round_data.prompt)

func _setup_paint():
	voice = "Pick a paint pot. Paint with your finger. " + round_data.prompt
	var texture = game.texture_for(round_data.get("emoji", ""))
	if texture:
		hero_image = texture.get_image()
		hero_image.convert(Image.FORMAT_RGBA8)
		hero_image.resize(320, 320)
	else:
		hero_image = Image.create(320, 320, false, Image.FORMAT_RGBA8)
		for y in range(320):
			for x in range(320):
				if Vector2(x - 160, y - 160).length() < 135: hero_image.set_pixel(x, y, Color.WHITE)
	var valid = {}
	for y in range(0, 320, 12):
		for x in range(0, 320, 12):
			if hero_image.get_pixel(x, y).a > .5: valid[str(x / 12) + ":" + str(y / 12)] = true
	paint_required = maxi(10, int(valid.size() * .6))
	paint_image = Image.create(320, 320, false, Image.FORMAT_RGBA8)
	paint_texture = ImageTexture.create_from_image(paint_image)
	var sprite = Sprite2D.new()
	sprite.texture = ImageTexture.create_from_image(hero_image)
	sprite.position = Vector2(665, 330)
	sprite.scale = Vector2.ONE * 350 / 320
	var shader = Shader.new()
	shader.code = "shader_type canvas_item; uniform sampler2D paint_map; void fragment(){vec4 base=texture(TEXTURE,UV); vec4 ink=texture(paint_map,UV); float l=dot(base.rgb,vec3(0.299,0.587,0.114)); COLOR=vec4(mix(vec3(0.83+l*0.14),ink.rgb*(0.8+l*0.2),ink.a),base.a);}"
	var material = ShaderMaterial.new()
	material.shader = shader
	material.set_shader_parameter("paint_map", paint_texture)
	sprite.material = material
	add_child(sprite)

func _seeded_shuffle(array):
	var rng = RandomNumberGenerator.new()
	rng.seed = absi(round_data.id.hash())
	for i in range(array.size() - 1, 0, -1):
		var j = rng.randi_range(0, i)
		var item = array[i]; array[i] = array[j]; array[j] = item

func _draw():
	if not font: return
	_environment()
	match action:
		"CONNECT", "SORT":
			for home in homes: _tree_home(home)
		"ORDER", "SENTENCE", "WORD", "PATH":
			for i in range(task.sequence.size()):
				if i < progress: _label(str(task.sequence[i]), Vector2(200 + i * 115, 152), 25, Color("3b716c"))
			_draw_flag(Vector2(1150, 540))
		"MAKE_SET": _draw_basket()
		"TENS": _draw_train()
		"CLOCK": _draw_clock()
		"TRACE": _draw_trace()
		"COLOUR": _draw_studio()
		"POSITION": _draw_toyhouse()
		"COMPARE": _draw_bridges()
	if action in ["PICK", "HUNT", "MEMORY"]:
		_draw_flag(Vector2(1180, 565))
		var texture = game.texture_for("🧺")
		if texture: draw_texture_rect(texture, Rect2(1100, 470, 100, 100), false)

func _environment():
	var studio = action in ["TRACE", "COLOUR", "POSITION"]
	var sky = Color("cbeff4") if not studio else Color("fce7d4")
	# Scenery runs past both edges: wide phones show more of the world, not black bars.
	draw_rect(Rect2(-400, 0, 2080, 720), sky)
	draw_circle(Vector2(1130, 140), 54, Color("ffdd79"))
	for i in range(12):
		var a = i * TAU / 12 + time * .015
		draw_line(Vector2(1130, 140) + Vector2(cos(a), sin(a)) * 68, Vector2(1130, 140) + Vector2(cos(a), sin(a)) * 78, Color("ffdd79"), 5, true)
	for i in range(4):
		var cloud_at = Vector2(fmod(120 + i * 370 + time * 4, 1540) - 100, 140 + (i % 2) * 50)
		for j in range(3): draw_circle(cloud_at + Vector2(j * 35, -sin(j * 1.4) * 17), 35, Color(1, 1, 1, .55))
	_hill(Vector2(250, 620), Vector2(650, 300), Color("b5dbb3"))
	_hill(Vector2(1040, 650), Vector2(650, 390), Color("91cda5"))
	draw_rect(Rect2(-400, 600, 2080, 120), Color("77b887"))
	draw_rect(Rect2(-400, 630, 2080, 90), Color("d4bc87"))
	for i in range(-10, 44):
		var x = i * 41 + 10
		draw_line(Vector2(x, 623), Vector2(x + 5, 609 - (i % 3) * 4), Color("579d6e"), 3)
	if action in ["PICK", "HUNT", "PATH", "ORDER", "MEMORY"]:
		var river = PackedVector2Array([Vector2(-400, 475)])
		for i in range(-10, 43): river.append(Vector2(i * 40, 478 + sin(i * .4) * 20))
		river.append_array(PackedVector2Array([Vector2(1680, 625), Vector2(-400, 625)]))
		draw_colored_polygon(river, Color("70c4d8"))
		for i in range(16):
			var x = fmod(i * 113 + time * 13, 1280)
			draw_arc(Vector2(x, 540 + (i % 3) * 24), 16, 0, PI, 14, Color(1, 1, 1, .3), 2)
	if studio:
		draw_rect(Rect2(75, 130, 1130, 485), Color("fff6e6"))
		draw_rect(Rect2(75, 610, 1130, 18), Color("bd875a"))
		for x in [100, 1180]: draw_rect(Rect2(x, 625, 20, 95), Color("a9744d"))
	else:
		_tree(Vector2(85, 485), 1.0)
		_tree(Vector2(1210, 505), .9)
	for i in range(-3, 13):
		var at = Vector2(i * 132 + 28, 650 + (absi(i) % 2) * 35)
		draw_line(at, at - Vector2(0, 19), Color("61926a"), 3)
		for j in range(5): draw_circle(at - Vector2(0, 23) + Vector2(cos(j * TAU / 5), sin(j * TAU / 5)) * 8, 7, Color("fff2c3") if i % 2 == 0 else Color("efb9bc"))
		draw_circle(at - Vector2(0, 23), 5, Color("f2c45a"))

func _hill(at: Vector2, size_hill: Vector2, colour: Color):
	var points = PackedVector2Array()
	for i in range(40): points.append(at + Vector2(cos(PI + i * PI / 39), sin(PI + i * PI / 39)) * size_hill)
	points.append(at + Vector2(size_hill.x, 100)); points.append(at + Vector2(-size_hill.x, 100))
	draw_colored_polygon(points, colour)

func _tree(at: Vector2, scale_tree: float):
	draw_rect(Rect2(at + Vector2(-18, -200) * scale_tree, Vector2(36, 210) * scale_tree), Color("a47b5a"))
	for offset in [Vector2(-38, -210), Vector2(38, -220), Vector2(0, -280)]:
		draw_circle(at + offset * scale_tree, 76 * scale_tree, Color("6ab18c"))
		draw_circle(at + (offset + Vector2(-12, -13)) * scale_tree, 51 * scale_tree, Color("82c69a"))

func _tree_home(home):
	# Vertical delivery houses must fit the 112-pixel path spacing, so a CONNECT house is
	# small and carries its sign beside it, not underneath (where the next roof would cover it).
	var vertical = action == "CONNECT"
	var k = .55 if vertical else 1.0
	var at = home.at + (Vector2(-70, 0) if vertical else Vector2.ZERO)
	draw_rect(Rect2(at - Vector2(72, 34) * k, Vector2(144, 94) * k), Color("dba475"))
	draw_colored_polygon(PackedVector2Array([at + Vector2(-91, -34) * k, at + Vector2(0, -94) * k, at + Vector2(91, -34) * k]), Color("6eaf91"))
	draw_circle(at - Vector2(0, 8) * k, 24 * k, Color("685b4c"))
	if vertical:
		draw_style_box(_style(Color("fff0cd"), 8), Rect2(home.at + Vector2(-10, -18), Vector2(170, 36)))
		_label(home.label, home.at + Vector2(75, 7), 20, Color("5c6653"))
	else:
		draw_style_box(_style(Color("fff0cd"), 8), Rect2(at + Vector2(-90, 64), Vector2(180, 40)))
		_label(home.label, at + Vector2(0, 87), 20, Color("5c6653"))
	if home.get("count", 0) > 0:
		draw_circle(at + Vector2(52, -50) * k, 15, Color("ffd86a"))

func _draw_flag(at):
	draw_line(at, at - Vector2(0, 105), Color("9a7d61"), 7)
	draw_colored_polygon(PackedVector2Array([at - Vector2(0, 104), at + Vector2(61, -85), at + Vector2(0, -65)]), Color("ef9681"))

func _draw_basket():
	# The order hangs on a tree branch. The basket really moves beneath falling rigid bodies.
	var order = "Catch " + str(target) if target > 0 else "Empty the basket"
	var order_width = maxf(230, font.get_string_size(order, HORIZONTAL_ALIGNMENT_LEFT, -1, 28).x + 56)
	draw_style_box(_style(Color("fff0c4"), 14), Rect2(640 - order_width / 2, 100, order_width, 70))
	_label(order, Vector2(640, 147), 28, Color("7d7752"))
	var at = Vector2(basket_x, 560)
	if caught == 0 and target > 0 and not basket_moved:
		# Show what to do before the first catch: a bobbing "slide me" with arrows.
		var bob = sin(time * 4) * 6
		_label("Slide the basket", at + Vector2(0, -132 + bob), 24, Color("5c6653"))
		for side in [-1, 1]:
			var tip = at + Vector2(side * 175, -10)
			draw_colored_polygon(PackedVector2Array([tip, tip + Vector2(-side * 22, -15), tip + Vector2(-side * 22, 15)]), Color.WHITE)
	draw_arc(at - Vector2(0, 30), 76, PI, TAU, 40, Color("ae7952"), 9, true)
	draw_colored_polygon(PackedVector2Array([at + Vector2(-85, -35), at + Vector2(85, -35), at + Vector2(65, 52), at + Vector2(-65, 52)]), Color("d7a06b"))
	for i in range(5): draw_line(at + Vector2(-70, i * 16 - 22), at + Vector2(70, i * 16 - 22), Color("bb895c"), 3)
	var texture = game.texture_for(round_data.get("emoji", "🍎"))
	if texture:
		for i in range(caught): draw_texture_rect(texture, Rect2(at + Vector2(-58 + (i % 5) * 24, -41 - (i / 5) * 23), Vector2(32, 32)), false)
	_label(str(caught), at + Vector2(0, 35), 27, Color("fff1d0"))
	if caught == 0 and target > 0:
		draw_line(Vector2(basket_x - 140, 580), Vector2(basket_x - 105, 580), Color.WHITE, 4)
		draw_line(Vector2(basket_x + 105, 580), Vector2(basket_x + 140, 580), Color.WHITE, 4)
	if target == 0:
		draw_arc(Vector2(170, 560), 45, .4, 2.7, 20, Color("f5d38c"), 5)
		_label("Tip here", Vector2(160, 650), 22, Color("655b45"))

func _draw_train():
	draw_line(Vector2(480, 600), Vector2(1220, 600), Color("6a8179"), 7)
	for i in range(16): draw_rect(Rect2(490 + i * 48, 587, 10, 30), Color("a98462"))
	_label("Destination " + str(target), Vector2(860, 155), 34, Color("3d736f"))
	for index in range(2):
		var at = Vector2(730 + index * 290, 440)
		draw_style_box(_style(Color("73b9b5") if index == 0 else Color("f4be78"), 18), Rect2(at - Vector2(122, 37), Vector2(244, 155)))
		for x in [-80, 80]:
			draw_circle(at + Vector2(x, 131), 30, Color("4b6975")); draw_circle(at + Vector2(x, 131), 14, Color("d3e7df"))
		_label("Tens" if index == 0 else "Ones", at + Vector2(0, 94), 27, Color("fff9e5"))
		var count = tens if index == 0 else ones
		for i in range(count):
			var p = at + Vector2(-85 + (i % 5) * 40, -20 - (i / 5) * 55)
			if index == 0:
				for stick in range(10): draw_line(p + Vector2(stick * 3, -33), p + Vector2(stick * 3, 22), Color("a77952"), 2)
				draw_line(p + Vector2(-2, -3), p + Vector2(30, -3), Color("e88371"), 5)
			else: draw_circle(p + Vector2(8, 8), 13, Color("d88156"))
	# Source crates are drawing objects that can be picked up again and again.
	_label("Bundles of ten", Vector2(230, 218), 24, Color("4b7467"))
	_label("Loose ones", Vector2(230, 400), 24, Color("4b7467"))

func _draw_clock():
	var center_clock = Vector2(715, 350)
	draw_style_box(_style(Color("edbc89"), 25), Rect2(490, 145, 450, 500))
	draw_colored_polygon(PackedVector2Array([Vector2(465, 160), Vector2(715, 95), Vector2(965, 160)]), Color("7eacaa"))
	draw_circle(center_clock + Vector2(0, 6), 195, Color("d49a71"))
	draw_circle(center_clock, 188, Color("fff9df"))
	for i in range(1, 13):
		var angle = i * TAU / 12 - PI / 2
		_label(str(i), center_clock + Vector2(cos(angle), sin(angle)) * 156 + Vector2(0, 10), 29, Color("547277"))
	draw_line(center_clock, center_clock + Vector2(0, -130), Color("e6a374"), 9, true)
	var angle_hand = hand_hour * TAU / 12 - PI / 2
	draw_line(center_clock, center_clock + Vector2(cos(angle_hand), sin(angle_hand)) * 92, Color("549e9e"), 16, true)
	draw_circle(center_clock, 17, Color("5a777e"))
	_label(str(target) + " o'clock", Vector2(260, 285), 35, Color("5a777e"))
	var sun = Vector2(260, 385)
	draw_circle(sun, 50, Color("f8d06d"))
	draw_circle(sun + Vector2(-15, -4), 4, Color("92714b")); draw_circle(sun + Vector2(15, -4), 4, Color("92714b"))
	draw_arc(sun + Vector2(0, 3), 18, .1, PI - .1, 15, Color("92714b"), 3)

func _draw_trace():
	for i in range(trace_points.size()):
		draw_circle(trace_points[i], 5.8, Color("e3b97d") if not trace_seen.has(i) else Color("70b9a6"))
	draw_circle(guide, 24, Color(1, .9, .5, .22))
	draw_circle(guide, 12, Color("ffe39c"))
	draw_circle(guide - Vector2(4, 3), 9, Color(1, 1, 1, .65))
	_label("Follow the firefly", Vector2(640, 570), 26, Color("927459"))

func _draw_studio():
	var names = colours.keys()
	for i in range(9):
		var at = Vector2(182 + i * 115, 609)
		draw_rect(Rect2(at - Vector2(34, 20), Vector2(68, 50)), colours[names[i]])
		draw_arc(at - Vector2(0, 15), 34, PI, TAU, 25, Color("ad9272"), 4)
		draw_circle(at - Vector2(0, 18), 34, colours[names[i]])
		if names[i] == paint: draw_arc(at - Vector2(0, 18), 42, 0, TAU, 35, Color("fff9dd"), 4)
	_label("Paint it " + str(task.rule).to_lower(), Vector2(665, 116), 25, Color("927459"))

func _draw_toyhouse():
	var at = Vector2(880, 420)
	draw_colored_polygon(PackedVector2Array([at + Vector2(-130, -80), at + Vector2(-40, -120), at + Vector2(150, -100), at + Vector2(120, -65)]), Color("eec28c"))
	draw_style_box(_style(Color("d9a36e"), 12), Rect2(at - Vector2(130, 65), Vector2(260, 155)))
	draw_rect(Rect2(at + Vector2(-85, 10), Vector2(170, 40)), Color("b28056"))
	# Raise the toy box so 'under' is a real reachable gap.
	for x in [-105, 105]: draw_rect(Rect2(at + Vector2(x, 90), Vector2(15, 74)), Color("b28056"))
	_label("Bunny's toy box", Vector2(880, 270), 25, Color("927459"))

func _draw_bridges():
	var rule = task.rule
	var values = [int(task.amount), int(task.otherAmount)]
	for i in range(2):
		var center_x = 410 + i * 480
		if rule == "height":
			for j in range(values[i]):
				draw_style_box(_style(Color("e1b37d") if j % 2 == 0 else Color("f1cf9c"), 8), Rect2(center_x - 90, 580 - j * 60, 180, 55))
		elif rule == "length":
			var width_bridge = values[i] * 43
			for j in range(values[i]): draw_style_box(_style(Color("e1b37d"), 6), Rect2(center_x - width_bridge / 2 + j * 43, 365, 41, 40))
			draw_line(Vector2(center_x - width_bridge / 2, 358), Vector2(center_x + width_bridge / 2, 358), Color("a87d55"), 4)
		elif rule == "weight":
			var y = 300 + values[i] * 35
			draw_line(Vector2(center_x - 100, y), Vector2(center_x + 100, y), Color("8e7b62"), 8)
			for j in range(values[i]): draw_circle(Vector2(center_x - 55 + (j % 3) * 48, y - 23 - (j / 3) * 47), 22, Color("809d9d"))
			draw_line(Vector2(center_x, 180), Vector2(center_x, y), Color("a98c6a"), 3)

func _style(colour: Color, radius = 22):
	var style = StyleBoxFlat.new()
	style.bg_color = colour
	style.set_corner_radius_all(radius)
	return style

func _label(value: String, at: Vector2, size_text: int, colour: Color):
	var width = font.get_string_size(value, HORIZONTAL_ALIGNMENT_LEFT, -1, size_text).x
	draw_string(font, at - Vector2(width / 2, 0), value, HORIZONTAL_ALIGNMENT_LEFT, -1, size_text, colour)
