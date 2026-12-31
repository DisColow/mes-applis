// Les camps de NORMA aspirent la couleur autour d'eux. Libérés, une vague arc-en-ciel la rend, du centre vers le bord.
uniform vec4 camps[4];  // x, z, rayon gris, rayon déjà repeint (négatif : rien).

float volee(vec2 p) {
	float f = 0.0;
	for (int k = 0; k < 4; k++) {
		float d = distance(p, camps[k].xy);
		f = max(f, (1.0 - smoothstep(camps[k].z - 5.0, camps[k].z + 0.01, d)) * smoothstep(camps[k].w - 1.0, camps[k].w + 1.0, d));
	}
	return f;
}

vec3 delavee(vec3 c) {
	return vec3(dot(c, vec3(0.3, 0.55, 0.15))) * vec3(0.88, 0.92, 1.0);
}

// Le front de la vague, tant qu'elle avance.
vec3 vague(vec3 c, vec2 p) {
	for (int k = 0; k < 4; k++) {
		if (camps[k].w > 0.0 && camps[k].w < camps[k].z) {
			float e = (camps[k].w - distance(p, camps[k].xy)) / 6.0;
			if (e > 0.0 && e < 1.0) {
				vec3 arc = clamp(abs(fract(vec3(e * 0.85) + vec3(0.0, 0.667, 0.333)) * 6.0 - 3.0) - 1.0, 0.0, 1.0);
				c = mix(c, arc, 0.8 * (1.0 - e * e));
			}
		}
	}
	return c;
}
