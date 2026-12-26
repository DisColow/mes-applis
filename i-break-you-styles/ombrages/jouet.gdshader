shader_type spatial;
render_mode cull_back;
#include "commun.gdshaderinc"
uniform float brillance = 0.3;

void vertex() {
	COLOR.rgb = mix(COLOR.rgb, lineaire(COLOR.rgb), densite);
	normale_monde = normalize((MODEL_MATRIX * vec4(NORMAL, 0.0)).xyz);
	VERTEX = souffle(VERTEX, MODEL_MATRIX);
}

void fragment() {
	ALBEDO = COLOR.rgb;
	float r = pow(1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0), 2.5);
	EMISSION = ALBEDO * mix(amb_bas, amb_haut, normale_monde.y * 0.5 + 0.5) + amb_haut * r * 0.16 * step(0.01, brillance);
}

void light() {
	// Lumière qui déborde sur les bords, comme sur de la pâte à modeler, et un reflet de plastique.
	float n = clamp((dot(NORMAL, LIGHT) + 0.4) / 1.4, 0.0, 1.0);
	DIFFUSE_LIGHT += n * n * mix(0.0, 1.0, ATTENUATION) * LIGHT_COLOR / PI;
	float s = pow(clamp(dot(NORMAL, normalize(LIGHT + VIEW)), 0.0, 1.0), 48.0);
	SPECULAR_LIGHT += s * brillance * ATTENUATION * LIGHT_COLOR / PI;
}
