class_name Vitrine
extends SubViewportContainer
## Un petit objet 3D qui tourne dans une fenêtre, même jeu en pause.

var _objet := MeshInstance3D.new()


## pose : comment l'objet se tient, une arme se présente tête en haut.
## bout : une seconde pièce, comme l'avant d'une chaussure, et sa place.
func _init(m: Mesh, cote := 92, eteint := false, bout: Mesh = null, place := Transform3D(), pose := Basis()) -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	mouse_filter = Control.MOUSE_FILTER_IGNORE
	custom_minimum_size = Vector2(cote, cote)
	stretch = true
	var v := SubViewport.new()
	v.own_world_3d = true
	v.transparent_bg = true
	v.msaa_3d = Viewport.MSAA_4X
	v.size = Vector2i(cote, cote)
	add_child(v)
	_objet.mesh = m
	var b := m.get_aabb()
	if bout:
		var n := MeshInstance3D.new()
		n.mesh = bout
		n.transform = place
		_objet.add_child(n)
		b = b.merge(place * bout.get_aabb())
	var pivot := b.get_center()
	var taille := b.size.length()
	_objet.transform = Transform3D(pose, -(pose * pivot))
	var tourne := Node3D.new()
	tourne.name = "tourne"
	tourne.add_child(_objet)
	v.add_child(tourne)
	var l := DirectionalLight3D.new()
	l.rotation = Vector3(-0.8, 0.5, 0)
	l.light_energy = 1.3
	v.add_child(l)
	var e := Environment.new()
	e.background_mode = Environment.BG_CLEAR_COLOR
	e.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	e.ambient_light_color = Color(0.85, 0.85, 1.0)
	e.ambient_light_energy = 0.6
	var cam := Camera3D.new()
	cam.environment = e
	cam.fov = 30.0
	var d := Vector3(0, 0.42, 1).normalized() * taille * 1.75
	cam.transform = Transform3D(Basis.looking_at(-d), d)
	v.add_child(cam)
	if eteint:
		modulate = Color(0.75, 0.75, 0.8)


func _process(dt: float) -> void:
	get_child(0).get_node("tourne").rotate_y(dt * 1.1)
