shader_type spatial;
render_mode specular_disabled, cull_back;
#include "commun.gdshaderinc"
uniform float trame = 9.0;

void vertex() {
	COLOR.rgb = mix(COLOR.rgb, lineaire(COLOR.rgb), densite);
	normale_monde = normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz);
	VERTEX = souffle(VERTEX, MODEL_MATRIX);
}

void fragment() {
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * amb_haut;
}

void light() {
	float l = clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION;
	// Deux aplats, et une trame de points d'imprimerie entre les deux.
	vec2 p = mat2(vec2(0.7071, 0.7071), vec2(-0.7071, 0.7071)) * FRAGCOORD.xy / trame;
	float point = length(fract(p) - 0.5);
	float plein = smoothstep(0.36, 0.4, l);
	float points = smoothstep(point - 0.06, point + 0.06, clamp((l - 0.04) * 2.0, 0.0, 0.72));
	DIFFUSE_LIGHT += max(plein, points * step(0.04, l)) * LIGHT_COLOR / PI;
}
