class_name Styles
extends RefCounted
## Les cinq looks comparés. La scène, le héros et la physique sont les mêmes partout :
## seuls changent les formes, les couleurs, la lumière et les matières.

enum { ACTUEL, AUBE, BD, JOUET, VOXEL }
enum Rendu { FACETTE, LISSE, VOXEL }

const NOMS := ["Actuel", "Aube sauvage", "Bande dessinée", "Jouets", "Voxel"]
const PHRASES := [
	"Le prototype, pour comparer",
	"Low poly doré, herbes hautes et brume",
	"Low poly encré, aplats et trame de points",
	"Low poly tout rond, comme des jouets",
	"Tout en petits cubes, même le héros",
]
const ACCENTS := [Color(0.42, 0.62, 0.95), Color(1.0, 0.62, 0.26), Color(0.95, 0.27, 0.3), Color(1.0, 0.56, 0.72), Color(0.4, 0.8, 0.42)]
const RENDU := [Rendu.FACETTE, Rendu.FACETTE, Rendu.LISSE, Rendu.LISSE, Rendu.VOXEL]

## Couleurs de chaque style, dans l'ordre des noms ci-dessus.
const PALETTE := {
	"herbe": [Color(0.55, 0.72, 0.36), Color(0.49, 0.56, 0.24), Color(0.48, 0.8, 0.35), Color(0.6, 0.84, 0.5), Color(0.44, 0.72, 0.31)],
	"herbe2": [Color(0.6, 0.76, 0.4), Color(0.66, 0.62, 0.27), Color(0.6, 0.88, 0.4), Color(0.7, 0.9, 0.56), Color(0.53, 0.79, 0.36)],
	"chemin": [Color(0.8, 0.68, 0.48), Color(0.66, 0.53, 0.4), Color(0.98, 0.83, 0.52), Color(0.98, 0.86, 0.68), Color(0.82, 0.68, 0.46)],
	"pente": [Color(0.45, 0.62, 0.36), Color(0.36, 0.45, 0.25), Color(0.3, 0.66, 0.4), Color(0.48, 0.75, 0.52), Color(0.36, 0.62, 0.3)],
	"roche": [Color(0.6, 0.52, 0.5), Color(0.5, 0.4, 0.39), Color(0.62, 0.52, 0.72), Color(0.76, 0.7, 0.82), Color(0.55, 0.55, 0.6)],
	"neige": [Color(0.93, 0.92, 0.94), Color(0.98, 0.88, 0.78), Color(1, 1, 1), Color(1, 0.98, 1), Color(0.96, 0.98, 1)],
	"tronc": [Color(0.42, 0.27, 0.2), Color(0.37, 0.23, 0.17), Color(0.62, 0.34, 0.24), Color(0.8, 0.58, 0.42), Color(0.45, 0.31, 0.2)],
	"pin": [Color(0.24, 0.55, 0.45), Color(0.17, 0.35, 0.28), Color(0.1, 0.56, 0.47), Color(0.36, 0.72, 0.6), Color(0.18, 0.46, 0.32)],
	"feuille": [Color(0.5, 0.72, 0.32), Color(0.8, 0.45, 0.17), Color(1.0, 0.7, 0.2), Color(1.0, 0.66, 0.74), Color(0.93, 0.56, 0.68)],
	"mur": [Color(0.95, 0.86, 0.68), Color(0.78, 0.6, 0.42), Color(1.0, 0.87, 0.55), Color(1.0, 0.92, 0.78), Color(0.86, 0.72, 0.5)],
	"toit": [Color(0.82, 0.36, 0.26), Color(0.62, 0.25, 0.18), Color(0.93, 0.27, 0.25), Color(0.96, 0.45, 0.42), Color(0.78, 0.29, 0.24)],
	"tour": [Color(0.64, 0.67, 0.72), Color(0.56, 0.54, 0.56), Color(0.6, 0.7, 0.92), Color(0.74, 0.8, 0.95), Color(0.62, 0.65, 0.72)],
	"volet": [Color(0.35, 0.48, 0.55), Color(0.2, 0.42, 0.43), Color(0.1, 0.62, 0.75), Color(0.45, 0.78, 0.86), Color(0.22, 0.52, 0.6)],
	"verre": [Color(0.35, 0.62, 0.78), Color(1.0, 0.76, 0.4), Color(0.55, 0.88, 1.0), Color(0.7, 0.9, 1.0), Color(0.5, 0.8, 0.95)],
	"peau": [Color(0.93, 0.68, 0.5), Color(0.86, 0.56, 0.39), Color(1.0, 0.74, 0.54), Color(1.0, 0.78, 0.64), Color(0.93, 0.67, 0.49)],
	"cape": [Color(0.25, 0.55, 0.85), Color(0.14, 0.46, 0.62), Color(0.1, 0.45, 0.95), Color(0.36, 0.66, 0.98), Color(0.2, 0.48, 0.88)],
	"poussiere": [Color(0.9, 0.84, 0.72), Color(0.92, 0.72, 0.5), Color(1, 1, 1), Color(1.0, 0.95, 0.9), Color(0.88, 0.82, 0.7)],
	"nuage": [Color(0.97, 0.96, 1.0), Color(1.0, 0.82, 0.68), Color(1, 1, 1), Color(1, 1, 1), Color(1, 1, 1)],
}

## Lumière : soleil (direction d'où il vient), ambiance, ciel, brume.
const LUMIERE := [
	{"de": Vector3(-0.42, 0.75, 0.5), "soleil": Color(1, 0.93, 0.8), "force": 0.8, "haut": Color(0.34, 0.37, 0.475), "bas": Color(0.34, 0.37, 0.475),
		"ciel": [Color(0.25, 0.5, 0.82), Color(0.5, 0.66, 0.84), Color(0.98, 0.82, 0.66)], "halo": 0.2, "brume": Color(0.95, 0.82, 0.7), "de_a": [60.0, 320.0, 0.85], "diffuse": 0.0},
	{"de": Vector3(-0.8, 0.46, 0.3), "soleil": Color(1.0, 0.7, 0.4), "force": 1.3, "haut": Color(0.5, 0.55, 0.72), "bas": Color(0.46, 0.38, 0.42),
		"ciel": [Color(0.2, 0.36, 0.58), Color(0.62, 0.6, 0.64), Color(1.0, 0.72, 0.44)], "halo": 1.0, "brume": Color(0.93, 0.68, 0.5), "de_a": [18.0, 230.0, 0.92], "diffuse": 0.25},
	{"de": Vector3(-0.5, 0.72, 0.45), "soleil": Color(1, 0.97, 0.88), "force": 0.56, "haut": Color(0.53, 0.5, 0.7), "bas": Color(0.53, 0.5, 0.7),
		"ciel": [Color(0.12, 0.55, 0.95), Color(0.35, 0.75, 1.0), Color(1.0, 0.93, 0.62)], "halo": 0.0, "brume": Color(0.62, 0.86, 1.0), "de_a": [70.0, 330.0, 0.7], "diffuse": 0.0},
	{"de": Vector3(-0.55, 0.8, 0.35), "soleil": Color(1, 0.95, 0.86), "force": 0.62, "haut": Color(0.5, 0.54, 0.66), "bas": Color(0.48, 0.4, 0.45),
		"ciel": [Color(0.45, 0.74, 0.95), Color(0.7, 0.87, 0.98), Color(1.0, 0.9, 0.86)], "halo": 0.25, "brume": Color(0.9, 0.9, 0.96), "de_a": [45.0, 260.0, 0.85], "diffuse": 0.0},
	{"de": Vector3(-0.6, 0.62, 0.4), "soleil": Color(1.0, 0.9, 0.72), "force": 0.75, "haut": Color(0.46, 0.52, 0.66), "bas": Color(0.36, 0.33, 0.38),
		"ciel": [Color(0.24, 0.52, 0.9), Color(0.5, 0.76, 0.98), Color(0.86, 0.93, 1.0)], "halo": 0.0, "brume": Color(0.74, 0.87, 1.0), "de_a": [55.0, 280.0, 0.88], "diffuse": 0.0},
]
const EAU := [
	[Color(0.2, 0.45, 0.6), Color(0.5, 0.72, 0.8), Color(0.9, 0.95, 1.0)],
	[Color(0.12, 0.27, 0.33), Color(0.86, 0.6, 0.42), Color(1.0, 0.88, 0.62)],
	[Color(0.05, 0.5, 0.85), Color(0.15, 0.65, 0.95), Color(1, 1, 1)],
	[Color(0.36, 0.72, 0.9), Color(0.72, 0.92, 0.98), Color(1, 1, 1)],
	[Color(0.16, 0.42, 0.78), Color(0.38, 0.68, 0.95), Color(1, 1, 1)],
]

static var _matieres := {}


static func coul(nom: String, s: int) -> Color:
	return PALETTE[nom][s]


## Matière partagée. « vent » : balancement des feuilles (petit) ou des herbes (grand).
static func matiere(s: int, vent := 0.0, trait_ := true) -> ShaderMaterial:
	var cle := "%d/%.2f/%s" % [s, vent, trait_]
	if _matieres.has(cle):
		return _matieres[cle]
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/%s.gdshader" % ["aube", "aube", "bd", "jouet", "aube"][s])
	m.set_shader_parameter("vent", vent)
	m.set_shader_parameter("densite", [0.0, 0.45, 0.6, 0.45, 0.5][s])
	m.set_shader_parameter("amb_haut", LUMIERE[s].haut)
	m.set_shader_parameter("amb_bas", LUMIERE[s].bas)
	if s == AUBE:
		m.set_shader_parameter("force_lisere", 1.1)
	elif s == ACTUEL or s == VOXEL:
		m.set_shader_parameter("force_lisere", 0.0)
	if s == BD and trait_:
		var c := ShaderMaterial.new()
		c.shader = load("res://ombrages/contour.gdshader")
		c.set_shader_parameter("vent", vent)
		m.next_pass = c
	_matieres[cle] = m
	return m


static func signale_pied(p: Vector3) -> void:
	for m: ShaderMaterial in _matieres.values():
		if float(m.get_shader_parameter("vent")) >= 0.1:
			m.set_shader_parameter("pied", p)
			if m.next_pass:
				(m.next_pass as ShaderMaterial).set_shader_parameter("pied", p)


static func eau(s: int) -> ShaderMaterial:
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/eau.gdshader")
	m.set_shader_parameter("genre", s)
	m.set_shader_parameter("fond", EAU[s][0])
	m.set_shader_parameter("clair", EAU[s][1])
	m.set_shader_parameter("eclat", EAU[s][2])
	return m


static func environnement(s: int) -> Environment:
	var l: Dictionary = LUMIERE[s]
	var env := Environment.new()
	var ciel := Sky.new()
	var m := ShaderMaterial.new()
	m.shader = load("res://ombrages/ciel.gdshader")
	m.set_shader_parameter("haut", l.ciel[0])
	m.set_shader_parameter("milieu", l.ciel[1])
	m.set_shader_parameter("horizon", l.ciel[2])
	m.set_shader_parameter("soleil", l.soleil)
	m.set_shader_parameter("vers_soleil", l.de)
	m.set_shader_parameter("halo", l.halo)
	m.set_shader_parameter("genre", s)
	ciel.sky_material = m
	ciel.radiance_size = Sky.RADIANCE_SIZE_32
	env.background_mode = Environment.BG_SKY
	env.sky = ciel
	env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR
	env.ambient_light_color = Color.BLACK
	env.reflected_light_source = Environment.REFLECTION_SOURCE_DISABLED
	env.fog_enabled = true
	env.fog_mode = Environment.FOG_MODE_DEPTH
	env.fog_light_color = l.brume
	env.fog_depth_begin = l.de_a[0]
	env.fog_depth_end = l.de_a[1]
	env.fog_density = l.de_a[2]
	env.fog_sun_scatter = l.diffuse
	env.fog_sky_affect = 0.0
	env.tonemap_mode = Environment.TONE_MAPPER_LINEAR
	return env


static func regle_soleil(d: DirectionalLight3D, s: int) -> void:
	var l: Dictionary = LUMIERE[s]
	d.look_at_from_position(Vector3.ZERO, -(l.de as Vector3), Vector3.UP)
	d.light_color = l.soleil
	d.light_energy = l.force
	d.shadow_blur = [0.6, 1.0, 0.2, 2.2, 0.4][s]
