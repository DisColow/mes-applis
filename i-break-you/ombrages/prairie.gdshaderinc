// Les teintes peintes de la prairie et l'ombre des nuages. Le sol et l'herbe prennent la même couleur au même
// endroit : les brins se fondent dans le sol au lieu d'y être plantés.
uniform sampler2D taches : repeat_enable, filter_linear_mipmap;

vec3 prairie(vec3 c, vec2 p) {
	float grand = textureLod(taches, p * 0.0093, 0.0).r;
	float petit = textureLod(taches, p * 0.041 + vec2(0.37), 0.0).r;
	c = mix(c, c * vec3(0.5, 0.86, 0.85), 0.75 * smoothstep(0.5, 0.72, grand));
	c = mix(c, c * vec3(1.5, 1.08, 0.7), 0.6 * smoothstep(0.48, 0.28, grand));
	return c * vec3(0.8, 0.9, 0.85) * (0.86 + 0.24 * petit);
}

// 1 au soleil, moins sous un nuage. Tout dérive lentement avec le vent.
float sous_nuage(vec2 p, float temps) {
	return 1.0 - 0.55 * smoothstep(0.58, 0.66, textureLod(taches, p * 0.0042 + temps * vec2(0.004, 0.0022), 0.0).r);
}
