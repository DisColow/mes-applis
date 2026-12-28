// Le pouls de Morneville. `pouls` avance d'une unité par battement ; tout ce qui vit le partage.
uniform float pouls = 0.0;

// Deux coups rapprochés puis un silence, comme un cœur.
float battement(float p) {
	float u = fract(p);
	return exp(-pow((u - 0.12) / 0.07, 2.0)) + 0.6 * exp(-pow((u - 0.36) / 0.08, 2.0));
}
