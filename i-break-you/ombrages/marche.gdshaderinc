// Un soldat de l'armée : il suit le relief et marche tout seul, sans rien coûter au processeur.
uniform sampler2D relief : filter_nearest, repeat_disable;  // Hauteurs de la plaine, un point tous les 5 m.
uniform vec2 origine;
uniform float pas;
uniform float cases;

float hauteur(vec2 p) {
	vec2 g = clamp(vec2(p.x - origine.x, origine.y - p.y) / pas, vec2(0.0), vec2(cases - 0.001));
	ivec2 i = ivec2(floor(g));
	vec2 f = fract(g);
	float a = texelFetch(relief, i, 0).r;
	float c = texelFetch(relief, i + ivec2(1, 1), 0).r;
	if (f.x > f.y) {
		float b = texelFetch(relief, i + ivec2(1, 0), 0).r;
		return a + (b - a) * f.x + (c - b) * f.y;
	}
	float e = texelFetch(relief, i + ivec2(0, 1), 0).r;
	return a + (e - a) * f.y + (c - e) * f.x;
}

vec3 marche_au_pas(vec3 v, vec4 perso, vec2 place) {
	// perso (INSTANCE_CUSTOM) : décalage du pas, allure (0 arrêt, 1 marche, 2 fuite), nuance de la tenue.
	float t = TIME * (5.0 + 5.0 * perso.y) + perso.x * 6.283;
	float marche = min(perso.y, 1.0);
	if (v.y < 0.62) {
		v.z += sin(t + (v.x > 0.0 ? 3.1416 : 0.0)) * (0.62 - v.y) * 0.75 * marche;
	}
	v.y += abs(sin(t)) * 0.09 * marche;
	if (perso.y > 1.5 && v.y > 0.8) {  // Paniqué, il se balance en courant.
		v.x += sin(t) * 0.14 * (v.y - 0.8);
	}
	v.y += hauteur(place);
	return v;
}
