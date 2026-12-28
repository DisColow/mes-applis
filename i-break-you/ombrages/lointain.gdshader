shader_type spatial;
render_mode unshaded, shadows_disabled;
// La ville au-delà de la ville : des tours dans la brume, dont les fenêtres suivent le même pouls.
#include "pouls.gdshaderinc"
varying vec3 monde;
varying vec3 face;

void vertex() {
	monde = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	face = NORMAL;
}

void fragment() {
	vec2 p = vec2(abs(face.x) > 0.5 ? monde.z : monde.x, monde.y);
	vec2 c = fract(p / vec2(4.0, 5.0));
	float fenetre = step(0.3, c.x) * step(0.35, c.y) * step(abs(face.y), 0.5);
	float vague = battement(pouls - monde.y * 0.011 - length(monde.xz - vec2(0.0, -110.0)) * 0.004);
	ALBEDO = COLOR.rgb * (0.88 + 0.12 * step(0.5, face.x)) * (1.0 - 0.22 * fenetre) + fenetre * vague * 0.16;
}
