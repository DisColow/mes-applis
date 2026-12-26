shader_type spatial;
render_mode specular_disabled;
#include "encre.gdshaderinc"

void vertex() {
	COLOR.rgb = dense(COLOR.rgb);
}

void fragment() {
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * ombre;
}

void light() {
	float l = clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION;
	DIFFUSE_LIGHT += aplat(l, FRAGCOORD.xy, VIEWPORT_SIZE.y) * LIGHT_COLOR / PI;
}
