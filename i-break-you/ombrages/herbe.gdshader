shader_type spatial;
render_mode specular_disabled, cull_disabled;
#include "encre.gdshaderinc"
// Une touffe rapetisse avant la limite où elle change de place : on ne la voit jamais apparaître.
uniform float portee = 42.0;
uniform vec3 centre;

void vertex() {
	COLOR.rgb = dense(COLOR.rgb);
	vec3 pied = MODEL_MATRIX[3].xyz;
	float loin = distance(pied.xz, centre.xz);
	VERTEX *= 1.0 - smoothstep(portee * 0.6, portee, loin);
	VERTEX.x += sin(TIME * 1.7 + pied.x * 0.4 + pied.z * 0.3) * 0.12 * VERTEX.y;
	NORMAL = vec3(0.0, 1.0, 0.0);
}

void fragment() {
	if (!FRONT_FACING) {
		NORMAL = -NORMAL;  // Les deux côtés d'un brin s'éclairent comme le sol.
	}
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * ombre;
}

void light() {
	DIFFUSE_LIGHT += step(0.36, ATTENUATION) * LIGHT_COLOR / PI;
}
