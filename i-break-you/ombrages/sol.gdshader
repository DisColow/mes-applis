shader_type spatial;
render_mode specular_disabled;
#include "encre.gdshaderinc"
#include "prairie.gdshaderinc"
#include "camps.gdshaderinc"
// Collines, routes et trottoirs : deux aplats sans trame, pour que les personnages ressortent.
// Alpha du sommet : 1 = de l'herbe, 0 = autre chose.
uniform float fadeur = 0.0;  // 1 : la ville grise a aspiré les couleurs.
varying vec3 monde;
varying float soleil;

void vertex() {
	COLOR.rgb = dense(COLOR.rgb);
	monde = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	soleil = sous_nuage(monde.xz, TIME);
	ALBEDO = mix(COLOR.rgb, prairie(COLOR.rgb, monde.xz), COLOR.a);
	ALBEDO = mix(ALBEDO, vec3(dot(ALBEDO, vec3(0.3, 0.55, 0.15))) * vec3(0.96, 0.99, 1.04), fadeur);
	ALBEDO = vague(mix(ALBEDO, delavee(ALBEDO), volee(monde.xz)), monde.xz);
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	float l = smoothstep(0.3, 0.52, clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION) * soleil;
	DIFFUSE_LIGHT += l * LIGHT_COLOR / PI;
}
