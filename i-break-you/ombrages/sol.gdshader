shader_type spatial;
render_mode specular_disabled;
#include "encre.gdshaderinc"
#include "prairie.gdshaderinc"
// Collines, routes et trottoirs : deux aplats sans trame, pour que les personnages ressortent.
// Alpha du sommet : 1 = de l'herbe, 0 = autre chose.
varying vec3 monde;
varying float soleil;

void vertex() {
	COLOR.rgb = dense(COLOR.rgb);
	monde = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	soleil = sous_nuage(monde.xz, TIME);
	ALBEDO = mix(COLOR.rgb, prairie(COLOR.rgb, monde.xz), COLOR.a);
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	float l = smoothstep(0.3, 0.52, clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION) * soleil;
	DIFFUSE_LIGHT += l * LIGHT_COLOR / PI;
}
