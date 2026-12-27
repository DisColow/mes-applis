shader_type spatial;
render_mode specular_disabled;
#include "res://ombrages/marche.gdshaderinc"
#include "res://ombrages/encre.gdshaderinc"

void vertex() {
	VERTEX = marche_au_pas(VERTEX, INSTANCE_CUSTOM, (MODEL_MATRIX * vec4(0.0, 0.0, 0.0, 1.0)).xz);
	COLOR.rgb = dense(COLOR.rgb * (0.88 + 0.24 * INSTANCE_CUSTOM.z));
}

void fragment() {
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	float l = clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION;
	DIFFUSE_LIGHT += aplat(l, FRAGCOORD.xy, VIEWPORT_SIZE.y) * LIGHT_COLOR / PI;
}
