extends CharacterBody2D
## The travelling friend uses Godot's collision/physics loop and hops toward world goals.
var destination = Vector2(140, 585)
var jumping = false
var skin: Texture2D
var facing = 1.0
var elapsed = 0.0

func _ready():
	var collision = CollisionShape2D.new()
	var rect = RectangleShape2D.new()
	rect.size = Vector2(52, 65)
	collision.shape = rect
	add_child(collision)
	position = destination
	skin = load("res://art/art_1f430.webp")

func hop_to(target: Vector2):
	destination.x = clampf(target.x, 70, 1210)
	if is_on_floor(): velocity.y = -370
	jumping = true

func _physics_process(delta):
	elapsed += delta
	velocity.y += 900 * delta
	velocity.x = clampf((destination.x - position.x) * 4, -270, 270)
	if abs(velocity.x) > 5: facing = sign(velocity.x)
	move_and_slide()
	queue_redraw()

func _draw():
	draw_circle(Vector2(0, 32), 31, Color(0, 0, 0, .12))
	if skin: draw_texture_rect(skin, Rect2(-43, -53 + sin(elapsed * 5) * 2, 86, 86), false)
