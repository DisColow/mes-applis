shader_type sky;
// Un ciel peint : dégradé profond, gros cumulus à l'horizon, montagnes bleutées et soleil plat.
uniform vec3 haut : source_color = vec3(0.13, 0.42, 0.9);
uniform vec3 milieu : source_color = vec3(0.36, 0.72, 1.0);
uniform vec3 horizon : source_color = vec3(0.8, 0.93, 1.0);
uniform vec3 soleil : source_color = vec3(1.0, 0.97, 0.86);
uniform vec3 vers_soleil = vec3(-0.5, 0.72, 0.45);
uniform float fadeur = 0.0;
uniform sampler2D taches : repeat_enable, filter_linear;

float bruit(vec2 p) {
	return textureLod(taches, p, 0.0).r;
}

// Épaisseur d'un mur de cumulus ; positive dans le nuage. `tour` va de 0 à 1 autour de l'horizon.
float cumulus(float tour, float h) {
	float cime = 0.02 + 0.3 * smoothstep(0.35, 0.85, bruit(vec2(tour * 2.0, 0.13)));
	return cime - h + 0.13 * (bruit(vec2(tour * 7.0, h * 2.6)) - 0.5) + 0.05 * (bruit(vec2(tour * 19.0, h * 7.0)) - 0.5);
}

void sky() {
	float h = clamp(EYEDIR.y, 0.0, 1.0);
	vec3 s = normalize(vers_soleil);
	float a = clamp(dot(EYEDIR, s), 0.0, 1.0);
	vec3 c = mix(horizon, milieu, smoothstep(0.0, 0.28, h));
	c = mix(c, haut, smoothstep(0.2, 0.8, h));
	c = mix(c, soleil, 0.35 * pow(a, 6.0));
	float tour = atan(EYEDIR.x, EYEDIR.z) / 6.28318;

	// Voiles hauts et légers.
	vec2 p = EYEDIR.xz / (h + 0.3) * 0.23;
	float voile = smoothstep(0.56, 0.8, bruit(p * vec2(1.0, 1.9)) * 0.7 + bruit(p * 3.1) * 0.3);
	c = mix(c, vec3(1.0), 0.5 * voile * smoothstep(0.12, 0.35, h));

	// Cumulus : blancs du côté du soleil, bleu pâle dans les creux, en aplats doux.
	float d = cumulus(tour, h);
	float relief = d - cumulus(tour + 0.012 * sign(-EYEDIR.z * s.x + EYEDIR.x * s.z), h + 0.035);
	vec3 nuage = mix(vec3(0.66, 0.8, 0.97), vec3(1.0, 0.99, 0.96), smoothstep(-0.005, 0.03, relief - 0.028));
	nuage = mix(nuage, horizon, smoothstep(0.12, 0.0, h) * 0.6);
	c = mix(c, nuage, smoothstep(0.0, 0.012, d));

	// Deux rangs de montagnes noyées dans la brume.
	float loin = 0.045 + 0.1 * bruit(vec2(tour * 5.0, 0.61)) + 0.02 * bruit(vec2(tour * 23.0, 0.3));
	c = mix(c, vec3(0.62, 0.79, 0.97), smoothstep(0.0, 0.003, loin - h));
	float pres = 0.01 + 0.085 * bruit(vec2(tour * 8.0, 0.27)) + 0.016 * bruit(vec2(tour * 31.0, 0.8));
	c = mix(c, vec3(0.5, 0.7, 0.92), smoothstep(0.0, 0.003, pres - h));

	c = mix(c, soleil, smoothstep(0.988, 0.99, a));
	COLOR = mix(c, vec3(mix(0.8, dot(c, vec3(0.3, 0.55, 0.15)), 0.4)) * vec3(0.95, 0.98, 1.02), fadeur);
}
