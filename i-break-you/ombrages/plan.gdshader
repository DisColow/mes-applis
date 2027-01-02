shader_type canvas_item;
// La carte de la région : le vrai relief, en aplats de bande dessinée. Ce que le héros n'a pas vu n'est qu'un croquis au crayon.
#include "camps.gdshaderinc"
uniform sampler2D fond : filter_linear, repeat_disable;  // Couleur, et hauteur dans l'alpha.
uniform sampler2D voile : filter_linear, repeat_disable;  // Rouge : connu ; vert : déjà montré la dernière fois.
uniform vec4 boite;  // x, z, largeur, longueur, en mètres.
uniform vec2 points = vec2(221.0, 177.0);
uniform vec2 cases = vec2(56.0, 45.0);
uniform float encrage = 1.0;  // De 0 à 1 : les nouveaux endroits se colorient.
const vec3 ENCRE = vec3(0.1, 0.07, 0.17);
const vec3 PAPIER = vec3(0.97, 0.89, 0.74);
const vec3 CRAYON = vec3(0.52, 0.36, 0.28);

vec2 dans(vec2 uv, vec2 n) {
	return (uv * (n - 1.0) + 0.5) / n;
}

float haut(vec2 uv) {
	return texture(fond, dans(uv, points)).a;
}

void fragment() {
	vec2 p = boite.xy + UV * boite.zw;
	vec2 pas = vec2(5.0) / boite.zw;
	vec4 f = texture(fond, dans(UV, points));
	vec3 n = normalize(vec3(haut(UV - vec2(pas.x, 0.0)) - haut(UV + vec2(pas.x, 0.0)), 7.0, haut(UV - vec2(0.0, pas.y)) - haut(UV + vec2(0.0, pas.y))));
	float l = dot(n, normalize(vec3(-0.55, 0.62, -0.55)));  // Éclairée d'en haut à gauche, comme toutes les cartes.
	float ombre = 1.0 - smoothstep(0.36, 0.44, l);
	float clair = smoothstep(0.8, 0.86, l);
	// Les courbes de niveau, tous les huit mètres.
	float c = f.a / 8.0;
	float d = abs(fract(c + 0.5) - 0.5) / max(fwidth(c), 0.0001);
	float courbe = (1.0 - smoothstep(0.6, 1.5, d)) * step(0.5, c) * (1.0 - smoothstep(0.25, 0.5, fwidth(c)));
	// La trame de points, dans les ombres.
	vec2 g = mat2(vec2(0.7071, 0.7071), vec2(-0.7071, 0.7071)) * FRAGCOORD.xy / 7.0;
	float point = 1.0 - smoothstep(0.3, 0.4, length(fract(g) - 0.5));

	vec3 coul = mix(f.rgb, delavee(f.rgb), volee(p));
	coul = mix(coul, min(coul * 1.16 + 0.03, vec3(1.0)), clair);
	coul = mix(coul, coul * vec3(0.66, 0.6, 0.82), ombre);
	coul = mix(coul, coul * 0.84, ombre * point);
	coul = mix(coul, ENCRE, courbe * 0.3);

	vec3 croquis = mix(PAPIER, CRAYON, 0.1 * ombre + 0.16 * ombre * point + courbe * 0.3);
	vec2 v = texture(voile, dans(UV, cases)).rg;
	float vague = 0.07 * sin(p.x * 0.19 + 2.0 * sin(p.y * 0.07)) + 0.07 * sin(p.y * 0.23 + 2.0 * sin(p.x * 0.09));
	float e = mix(v.g, v.r, encrage) + vague * smoothstep(0.02, 0.2, max(v.r, v.g)) - 0.43;
	float w = max(fwidth(e), 0.001);
	vec3 fin = mix(croquis, coul, smoothstep(-w, w, e));
	fin = mix(fin, ENCRE, 0.75 * (1.0 - smoothstep(1.0, 2.2, abs(e) / w)));  // Le bord du coloriage.
	COLOR = vec4(fin, 1.0);
}
