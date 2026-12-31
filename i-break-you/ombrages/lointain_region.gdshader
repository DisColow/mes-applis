shader_type spatial;
render_mode unshaded, fog_disabled, shadows_disabled, skip_vertex_transform, cull_disabled;
// La région vue de très loin. La caméra s'arrête de voir à 420 m : au-delà de `debut`, chaque point est ramené vers l'œil le long du
// regard. Il garde sa place à l'écran et son rang en profondeur, et les montagnes du bout du monde se voient depuis le hameau.
// Les couleurs pâlissent par couches franches, comme des feuilles de papier les unes derrière les autres.
// UV2 : pour un repère géant, le centre de l'objet ; il n'apparaît que lorsque le vrai n'est plus dessiné.
uniform float debut = 300.0;
uniform vec3 brume : source_color = vec3(0.96, 0.87, 0.71);
varying float loin;
varying float cache;
varying vec3 coul;

vec3 lineaire(vec3 c) {
	return mix(pow((c + vec3(0.055)) * (1.0 / 1.055), vec3(2.4)), c * (1.0 / 12.92), lessThan(c, vec3(0.04045)));
}

void vertex() {
	vec3 v = (MODELVIEW_MATRIX * vec4(VERTEX, 1.0)).xyz;
	loin = length(v);
	cache = 0.0;
	if (UV2.x != 0.0) {
		cache = distance(CAMERA_POSITION_WORLD.xz, UV2) < 385.0 ? 1.0 : 0.0;
	}
	coul = lineaire(COLOR.rgb);
	if (loin > debut) {
		v *= (debut + (loin - debut) * 0.075) / loin;
	}
	VERTEX = v;
	NORMAL = (MODELVIEW_MATRIX * vec4(NORMAL, 0.0)).xyz;
}

void fragment() {
	if (loin < debut || cache > 0.001) {
		discard;
	}
	float t = clamp((loin - debut) / 800.0, 0.0, 1.0);
	float f = fwidth(t) * 1.5 + 0.004;
	float c = t * 5.0;
	float couche = (floor(c) + smoothstep(1.0 - f * 5.0, 1.0, fract(c))) / 5.0;
	ALBEDO = mix(coul, brume, 0.42 + 0.42 * mix(couche, t, 0.25));
}
