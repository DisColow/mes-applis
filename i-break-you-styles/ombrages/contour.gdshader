shader_type spatial;
// Trait d'encre : le même objet, un peu gonflé, vu de l'intérieur.
render_mode unshaded, cull_front, shadows_disabled;
#include "commun.gdshaderinc"
uniform vec3 encre : source_color = vec3(0.07, 0.05, 0.12);
uniform float trait = 0.0035;

void vertex() {
	vec3 n = vec3(UV, UV2.x);
	VERTEX = souffle(VERTEX, MODEL_MATRIX);
	vec4 v = MODELVIEW_MATRIX * vec4(VERTEX, 1.0);
	vec3 nv = normalize(mat3(MODELVIEW_MATRIX) * n + vec3(0.00001));
	v.xyz += nv * clamp(-v.z * trait, 0.018, 0.16);
	POSITION = PROJECTION_MATRIX * v;
}

void fragment() {
	ALBEDO = encre;
}
