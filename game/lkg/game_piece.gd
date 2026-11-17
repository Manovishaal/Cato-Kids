extends Area2D
## A touchable world object. Bobs, springs, speaks and flies into place; never a UI card.
signal pressed(piece)
signal dropped(piece, point)
var token = ""
var label = ""
var picture = ""
var payload = {}
var enabled = true
var draggable = false
var dragging = false
var revealed = true
var completed = false
var radius = 55.0
var home = Vector2.ZERO
var tint = Color("fff8df")
var texture: Texture2D
var pile = []
var font: Font
var phase = 0.0
var time = 0.0
var float_amount = 7.0
var skin = "bubble"
var pointer_offset = Vector2.ZERO
var pointer_id = -1

func _ready():
	font = load("res://art/nunito.ttf")
	home = position
	phase = fmod(float(token.hash()), 6.0)
	var shape = CollisionShape2D.new()
	var circle = CircleShape2D.new()
	circle.radius = radius + 12
	shape.shape = circle
	add_child(shape)
	input_pickable = false
	queue_redraw()

func _process(delta):
	time += delta
	if not dragging and not completed:
		position.y = home.y + sin(time * 1.7 + phase) * float_amount
	queue_redraw()

func touch_down(point: Vector2):
	if not enabled or completed: return
	if draggable:
		dragging = true
		pointer_offset = global_position - point
		z_index = 15
	else:
		pressed.emit(self)

func drag_to(point: Vector2):
	if dragging: global_position = point + pointer_offset

func touch_up(point: Vector2):
	if dragging:
		dragging = false
		z_index = 2
		dropped.emit(self, point)

func spring_home():
	dragging = false
	var tween = create_tween()
	tween.tween_property(self, "position", home, .35).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)

func collect(destination: Vector2):
	completed = true
	enabled = false
	var tween = create_tween().set_parallel()
	tween.tween_property(self, "position", destination, .5).set_trans(Tween.TRANS_QUAD).set_ease(Tween.EASE_IN)
	tween.tween_property(self, "scale", Vector2(.1, .1), .5)
	tween.tween_property(self, "modulate:a", 0.0, .5)

func _draw():
	if skin == "stone":
		draw_ellipse(Vector2(0, 8), Vector2(radius * 1.12, radius * .6), Color("7a9886"))
		draw_ellipse(Vector2(0, -2), Vector2(radius * 1.12, radius * .6), tint)
	elif skin == "nest":
		draw_circle(Vector2(0, 8), radius + 5, Color("bc8b59"))
		draw_circle(Vector2.ZERO, radius, tint if revealed else Color("67a965"))
	elif skin == "fruit":
		draw_circle(Vector2(0, 12), radius * .9, Color(0, 0, 0, .09))
	elif skin == "crate":
		draw_rect(Rect2(-48, -43, 96, 86), Color("d5a16b"))
		for y in [-27, 0, 27]: draw_line(Vector2(-48, y), Vector2(48, y), Color("ba8557"), 3)
		draw_line(Vector2(-40, -35), Vector2(40, 35), Color("e7bd88"), 7)
	else:
		draw_circle(Vector2(0, 7), radius + 3, Color(0, 0, 0, .08))
		draw_circle(Vector2.ZERO, radius, Color(tint, .94))
		draw_arc(Vector2.ZERO, radius - 4, -2.8, -1.4, 16, Color(1, 1, 1, .8), 4)
		if skin == "balloon": draw_line(Vector2(0, radius), Vector2(5, radius + 42), Color("88a19b"), 2)
	if not revealed:
		draw_string(font, Vector2(-12, 13), "?", HORIZONTAL_ALIGNMENT_LEFT, -1, 36, Color("ffffff"))
		return
	if not pile.is_empty():
		for i in range(pile.size()):
			draw_texture_rect(pile[i], Rect2(Vector2(-35 + (i % 2) * 32, -31 + (i / 2) * 33), Vector2(34, 34)), false)
	elif texture:
		var s = Vector2.ONE * radius * 1.4
		draw_texture_rect(texture, Rect2(-s / 2, s), false)
	elif picture in ["🪷", "🐍", "🐊"]:
		_draw_special(picture)
	elif picture in ["⚪", "🔵", "🔴", "🟡", "🟢", "🟥", "🟨", "🟩", "🔺", "🔷", "▭", "⬭"]:
		var colour = Color("63a9d8")
		if picture in ["🟥", "🔴", "🔺"]: colour = Color("e77b7c")
		if picture in ["🟨", "🟡"]: colour = Color("f3ce6f")
		if picture in ["🟩", "🟢"]: colour = Color("72b893")
		if picture in ["🟥", "🟨", "🟩"]: draw_rect(Rect2(-30, -30, 60, 60), colour)
		elif picture == "▭": draw_rect(Rect2(-38, -24, 76, 48), colour)
		elif picture == "⬭": draw_ellipse(Vector2.ZERO, Vector2(39, 24), colour)
		elif picture == "🔺": draw_colored_polygon(PackedVector2Array([Vector2(0, -36), Vector2(34, 28), Vector2(-34, 28)]), colour)
		elif picture == "🔷": draw_colored_polygon(PackedVector2Array([Vector2(0, -36), Vector2(32, 0), Vector2(0, 36), Vector2(-32, 0)]), colour)
		else: draw_circle(Vector2.ZERO, 32, colour)
	elif label.length() < 5:
		var fs = 36 if label.length() < 3 else 27
		var width = font.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, fs).x
		draw_string(font, Vector2(-width / 2, 11), label, HORIZONTAL_ALIGNMENT_LEFT, -1, fs, Color("344f63"))
	if (label.length() > 4 or texture) and pile.is_empty() and (label.is_empty() or label.unicode_at(0) < 0x2600):
		var size_text = 19 if label.length() < 17 else 15
		var width_text = font.get_string_size(label, HORIZONTAL_ALIGNMENT_LEFT, -1, size_text).x
		draw_string(font, Vector2(-width_text / 2, radius + 24), label, HORIZONTAL_ALIGNMENT_LEFT, -1, size_text, Color("2e4d59"))

func draw_ellipse(center: Vector2, size: Vector2, color: Color):
	var points = PackedVector2Array()
	for i in range(40): points.append(center + Vector2(cos(i * TAU / 40), sin(i * TAU / 40)) * size)
	draw_colored_polygon(points, color)

func _draw_special(key):
	if key == "🪷":
		for i in range(5): draw_ellipse(Vector2((i - 2) * 10, abs(i - 2) * 4), Vector2(13, 29), Color("f0a2c4"))
	elif key == "🐍":
		var points = PackedVector2Array()
		for i in range(40): points.append(Vector2(sin(i * .18) * 25, 35 - i * 1.8))
		draw_polyline(points, Color("52a25e"), 14, true)
		draw_circle(points[-1] + Vector2(4, -2), 11, Color("52a25e"))
		draw_circle(points[-1] + Vector2(7, -5), 2, Color("243a31"))
	else:
		draw_ellipse(Vector2.ZERO, Vector2(38, 18), Color("62a15c"))
		draw_rect(Rect2(20, -12, 29, 15), Color("62a15c"))
		draw_circle(Vector2(26, -14), 7, Color("62a15c"))
		draw_circle(Vector2(28, -16), 2, Color("243a31"))
