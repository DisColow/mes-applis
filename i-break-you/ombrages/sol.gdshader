shader_type spatial;
render_mode specular_disabled;
#include "encre.gdshaderinc"
#include "prairie.gdshaderinc"
#include "camps.gdshaderinc"
// Collines, routes et trottoirs : deux aplats sans trame, pour que les personnages ressortent.
// Alpha du sommet : 1 = de l'herbe, 0 = autre chose.
uniform float fadeur = 0.0;  // 1 : la ville grise a aspiré les couleurs.
uniform float falaise = 0.0;  // 1 : là où la pente est raide, la roche affleure.
varying vec3 monde;
varying float soleil;
varying vec3 peinte;
// Ce qui recouvre l'herbe : UV.x = sable, UV.y = peinture (couleur dans CUSTOM0), UV2.x = l'eau au-dessus, négatif au sec.
// Le bord passe là où le poids vaut un demi. Il est calculé au pixel : la grille du sol ne s'y voit pas.
const vec3 SABLE = vec3(0.98, 0.86, 0.6);
const vec3 VASE = vec3(0.42, 0.62, 0.62);

float nappe(float poids, float tremble) {
	float f = clamp(fwidth(poids), 0.004, 0.2);
	return smoothstep(0.5 - f, 0.5 + f, poids + tremble);
}

void vertex() {
	COLOR.rgb = dense(COLOR.rgb);
	peinte = dense(CUSTOM0.rgb);
	monde = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
}

void fragment() {
	soleil = sous_nuage(monde.xz, TIME);
	ALBEDO = mix(COLOR.rgb, prairie(COLOR.rgb, monde.xz), COLOR.a);
	float tremble = (textureLod(taches, monde.xz * 0.03, 0.0).r - 0.5) * 0.09;  // Un bord tracé à la main.
	ALBEDO = mix(ALBEDO, peinte, nappe(UV.y, tremble));
	float sable = nappe(UV.x, tremble);
	sable *= smoothstep(-2.05, -1.95, UV2.x + tremble * 6.0);  // Au pied d'une falaise, il s'arrête un peu au-dessus de l'eau.
	ALBEDO = mix(ALBEDO, dense(mix(SABLE, VASE, smoothstep(0.8, 4.0, UV2.x))), sable);
	if (falaise > 0.0) {
		float n = textureLod(taches, monde.xz * 0.045, 0.0).r - 0.5;
		float plat = (INV_VIEW_MATRIX * vec4(NORMAL, 0.0)).y;
		// Des bancs de roche superposés, un peu de travers, comme ceux des falaises des cascades (cascade.gd).
		float banc = monde.y * 0.42 + n * 1.6 + monde.x * 0.02;
		float teinte = fract(sin(floor(banc) * 12.9898) * 43758.5);
		vec3 roche = mix(vec3(0.93, 0.8, 0.85), vec3(0.93, 0.66, 0.68), teinte * 0.8) * (0.9 + 0.1 * step(0.14, fract(banc)));
		ALBEDO = mix(ALBEDO, dense(roche), smoothstep(0.765, 0.735, plat + n * 0.16) * (1.0 - sable) * falaise);
	}
	ALBEDO = mix(ALBEDO, vec3(dot(ALBEDO, vec3(0.3, 0.55, 0.15))) * vec3(0.96, 0.99, 1.04), fadeur);
	ALBEDO = vague(mix(ALBEDO, delavee(ALBEDO), volee(monde.xz)), monde.xz);
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	float l = smoothstep(0.3, 0.52, clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION) * soleil;
	DIFFUSE_LIGHT += l * LIGHT_COLOR / PI;
}
