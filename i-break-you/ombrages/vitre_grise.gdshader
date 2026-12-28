shader_type spatial;
render_mode specular_disabled;
// Les fenêtres de Morneville : une vague de lumière froide monte dans les tours à chaque battement.
#include "encre.gdshaderinc"
#include "pouls.gdshaderinc"
varying vec3 monde;

void vertex() {
	monde = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	COLOR.rgb = dense(COLOR.rgb);
}

void fragment() {
	float vitre = step(0.22, COLOR.r);
	vec3 maille = floor(monde / 1.6);
	float hasard = fract(sin(dot(maille, vec3(12.99, 78.23, 37.72))) * 43758.5);
	float vague = battement(pouls - monde.y * 0.011 - length(monde.xz - vec2(0.0, -110.0)) * 0.004);
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX) + vitre * vec3(0.72, 0.8, 0.86) * vague * step(0.45, hasard) * 0.7;
}

void light() {
	DIFFUSE_LIGHT += aplat(clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION, FRAGCOORD.xy, VIEWPORT_SIZE.y) * LIGHT_COLOR / PI;
}
