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
varying vec3 peinte;
varying flat float hasard;  // Une teinte par facette de roche.
// Ce qui recouvre l'herbe : UV.x = sable, UV.y = peinture (couleur dans CUSTOM0), UV2.x = l'eau au-dessus, négatif au sec ; UV2.y = la roche.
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
	hasard = fract(sin(dot(floor(monde.xz + 0.5), vec2(12.9898, 78.233))) * 437.585);
}

void fragment() {
	soleil = sous_nuage(monde.xz, TIME);
	ALBEDO = mix(COLOR.rgb, prairie(COLOR.rgb, monde.xz), COLOR.a);
	float tremble = (textureLod(taches, monde.xz * 0.03, 0.0).r - 0.5) * 0.09;  // Un bord tracé à la main.
	ALBEDO = mix(ALBEDO, peinte, nappe(UV.y, tremble));
	// Au pied d'une falaise, le sable s'arrête à une hauteur, pas au bord des mailles.
	float pied = 0.5 * smoothstep(0.18, 0.4, UV2.y) * smoothstep(0.3, 0.9, -UV2.x) * smoothstep(0.3, 0.5, UV.x);
	float roche = nappe(UV2.y + pied, tremble * 1.5) * (1.0 - smoothstep(0.05, 0.3, UV2.x));
	float sable = nappe(UV.x, tremble) * (1.0 - roche);
	ALBEDO = mix(ALBEDO, dense(mix(SABLE, VASE, smoothstep(0.8, 4.0, UV2.x))), sable);
	if (roche > 0.0) {  // À facettes, et des mêmes roses que les falaises des cascades (cascade.gd).
		vec3 plat = normalize(cross(dFdx(VERTEX), dFdy(VERTEX)));
		plat = plat * sign(dot(plat, NORMAL));
		float banc = monde.y * 0.3 + monde.x * 0.03 + tremble * 12.0;
		vec3 c = mix(vec3(0.95, 0.84, 0.88), vec3(0.96, 0.74, 0.75), 0.25 + 0.5 * hasard + 0.22 * step(0.5, fract(banc * 0.5)));
		ALBEDO = mix(ALBEDO, dense(c * (0.97 - 0.07 * hasard)), roche);
		NORMAL = normalize(mix(NORMAL, plat, roche));
	}
	ALBEDO = mix(ALBEDO, vec3(dot(ALBEDO, vec3(0.3, 0.55, 0.15))) * vec3(0.96, 0.99, 1.04), fadeur);
	ALBEDO = vague(mix(ALBEDO, delavee(ALBEDO), volee(monde.xz)), monde.xz);
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	float l = smoothstep(0.3, 0.52, clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION) * soleil;
	DIFFUSE_LIGHT += l * LIGHT_COLOR / PI;
}
