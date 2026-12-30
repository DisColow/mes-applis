class_name Planches
extends Node
## Range les dessins d'une illustration de dialogue (scripts/dialogue/illustration.gd) dans une ou deux grandes images.
## Essai « fabrique-images », avec un écran (xvfb-run) : écrit images/dialogues/<nom>-<n>.webp et <nom>.tres.

const COTE := Vector2i(2560, 4096)
const MARGE := 4


func fabrique(nom: String) -> void:
	var dossier := "res://images/dialogues/"
	DirAccess.make_dir_recursive_absolute(ProjectSettings.globalize_path(dossier))
	var il := Illustration.new(nom)
	var f := Illustration.FINESSE
	var cases := {}
	var morceaux: Array[Dictionary] = []
	for c in il._croquis:
		if cases.has(c.cle()):
			continue
		var encres: Array[Encre] = []
		var boite := Rect2()
		for k in c.combien:
			var e := Encre.new()
			e.commence(k, f)
			c.dessin.call(e)
			e.fini()
			encres.append(e)
			for a: Array in e._appels:
				for p: Vector2 in a[1]:
					boite = Rect2(p, Vector2.ZERO) if boite == Rect2() else boite.expand(p)
		boite = boite.grow(2.0)
		if boite.size.x > 1600.0:
			boite = boite.intersection(Illustration.CADRE)
		boite = Rect2((boite.position * f).floor() / f, (boite.size * f).ceil() / f)
		cases[c.cle()] = {"planches": [], "origine": boite.position, "regions": []}
		for e in encres:
			morceaux.append({"cle": c.cle(), "encre": e, "boite": boite})
	morceaux.sort_custom(func(a: Dictionary, b: Dictionary) -> bool: return a.boite.size.y > b.boite.size.y)
	var pages: Array[Control] = []
	var bas: Array[int] = []
	var ou := Vector2i(0, COTE.y + 1)
	var rang := 0
	for m in morceaux:
		var t := Vector2i((m.boite.size * f).ceil())
		if ou.x + t.x > COTE.x:
			ou = Vector2i(0, ou.y + rang + MARGE)
			rang = 0
		if ou.y + t.y > COTE.y:
			pages.append(Control.new())
			bas.append(0)
			ou = Vector2i.ZERO
			rang = 0
		var case := Control.new()  # Rien ne déborde chez la voisine.
		case.clip_contents = true
		case.position = ou
		case.size = t
		pages[-1].add_child(case)
		var n := Node2D.new()
		n.texture_repeat = CanvasItem.TEXTURE_REPEAT_ENABLED
		n.texture_filter = CanvasItem.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS
		n.scale = Vector2.ONE * f
		n.position = -m.boite.position * f
		var e: Encre = m.encre
		n.draw.connect(func() -> void: e.rends(n.get_canvas_item()))
		case.add_child(n)
		cases[m.cle].planches.append(pages.size() - 1)
		cases[m.cle].regions.append(Rect2(ou, t))
		rang = maxi(rang, t.y)
		bas[-1] = maxi(bas[-1], ou.y + t.y)
		ou.x += t.x + MARGE
	var chemins: Array[String] = []
	for k in pages.size():
		var im := await _photo(pages[k], Vector2i(COTE.x, bas[k]))
		im.fix_alpha_edges()
		chemins.append(dossier + "%s-%d.webp" % [nom, k])
		im.save_webp(chemins[k], false)
		print("%s : %s" % [chemins[k], im.get_size()])
	# Écrit à la main : les images ne sont pas encore importées.
	var texte := '[gd_resource type="Resource" load_steps=%d format=3]\n\n' % (chemins.size() + 1)
	for k in chemins.size():
		texte += '[ext_resource type="Texture2D" path="%s" id="%d"]\n' % [chemins[k], k]
	texte += "\n[resource]\nmetadata/planches = [%s]\nmetadata/cases = %s\n" % [", ".join(range(chemins.size()).map(func(k: int) -> String: return 'ExtResource("%d")' % k)), var_to_str(cases)]
	FileAccess.open(dossier + nom + ".tres", FileAccess.WRITE).store_string(texte)
	il.free()


## Le fond transparent mélange la couleur avec du noir : un deuxième passage la rend.
func _photo(page: Control, taille: Vector2i) -> Image:
	var a := _vue(taille)
	a.add_child(page)
	var b := _vue(taille)
	var r := TextureRect.new()
	r.texture = a.get_texture()
	r.size = taille
	var s := Shader.new()
	s.code = "shader_type canvas_item; render_mode blend_disabled; void fragment() { vec4 c = texture(TEXTURE, UV); COLOR = vec4(c.rgb / max(c.a, 0.004), c.a); }"
	r.material = ShaderMaterial.new()
	r.material.shader = s
	b.add_child(r)
	for k in 4:
		await RenderingServer.frame_post_draw
	var im := b.get_texture().get_image()
	im.convert(Image.FORMAT_RGBA8)
	a.queue_free()
	b.queue_free()
	return im


func _vue(taille: Vector2i) -> SubViewport:
	var v := SubViewport.new()
	v.size = taille
	v.transparent_bg = true
	v.disable_3d = true
	v.render_target_update_mode = SubViewport.UPDATE_ALWAYS
	add_child(v)
	return v
