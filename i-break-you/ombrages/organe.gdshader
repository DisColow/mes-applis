shader_type spatial;
render_mode specular_disabled;
// Tuyaux annelés qui avalent (UV.x : distance le long du tuyau, en mètres ; UV.y : son rayon).
#include "encre.gdshaderinc"
#include "pouls.gdshaderinc"
varying float bosse;

void vertex() {
	bosse = battement(pouls - UV.x * 0.03);
	VERTEX += NORMAL * UV.y * 0.55 * bosse;
	COLOR.rgb = dense(COLOR.rgb);
}

void fragment() {
	ALBEDO = COLOR.rgb;
	float bord = smoothstep(0.55, 0.75, 1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0));  // Un trait d'encre sur le contour.
	ALBEDO = mix(ALBEDO, vec3(0.05, 0.05, 0.08), bord);
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX) + (1.0 - bord) * vec3(0.16, 0.18, 0.2) * bosse;
}

void light() {
	DIFFUSE_LIGHT += aplat(clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION, FRAGCOORD.xy, VIEWPORT_SIZE.y) * LIGHT_COLOR / PI;
}
