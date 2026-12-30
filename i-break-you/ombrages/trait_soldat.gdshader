shader_type spatial;
render_mode unshaded, cull_front, shadows_disabled, depth_draw_never;
#include "marche.gdshaderinc"
#include "trait.gdshaderinc"

void vertex() {
	vec3 v = marche_au_pas(VERTEX, INSTANCE_CUSTOM, (MODEL_MATRIX * vec4(0.0, 0.0, 0.0, 1.0)).xz);
	// Au loin, le trait ne se verrait plus : on l'efface pour ne pas le dessiner.
	// Mesuré au centre du soldat, sinon une partie de ses triangles s'étirerait à travers l'écran.
	float loin = step(70.0, -(MODELVIEW_MATRIX * vec4(0.0, 0.0, 0.0, 1.0)).z);
	POSITION = mix(gonfle(v, vec3(UV, UV2.x), MODELVIEW_MATRIX, PROJECTION_MATRIX), vec4(2.0, 2.0, 2.0, 1.0), loin);
}

void fragment() {
	ALBEDO = encre;
}
