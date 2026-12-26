shader_type spatial;
render_mode specular_disabled, cull_back;
#include "commun.gdshaderinc"
uniform vec3 lisere : source_color = vec3(1.0, 0.7, 0.4);
uniform float force_lisere = 0.35;

void vertex() {
	COLOR.rgb = mix(COLOR.rgb, lineaire(COLOR.rgb), densite);
	normale_monde = normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz);
	VERTEX = souffle(VERTEX, MODEL_MATRIX);
}

void fragment() {
	ALBEDO = COLOR.rgb;
	float r = pow(1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0), 3.0);
	EMISSION = ALBEDO * mix(amb_bas, amb_haut, normale_monde.y * 0.5 + 0.5) + ALBEDO * lisere * r * force_lisere;
}

void light() {
	float n = clamp((dot(NORMAL, LIGHT) + 0.15) / 1.15, 0.0, 1.0);
	DIFFUSE_LIGHT += n * ATTENUATION * LIGHT_COLOR / PI;
}
