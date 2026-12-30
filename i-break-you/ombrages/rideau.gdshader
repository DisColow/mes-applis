shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled;
// Le rideau d'une cascade, en aplats : des filets de trois bleus, des traits blancs qui filent, l'écume en bas.
// UV en mètres : en travers, puis le long de la chute. `ouvert` : on est derrière, il se laisse voir au travers.
uniform float demi = 4.0;
uniform float haut = 12.0;
uniform vec2 grotte = vec2(3.0, 4.8);
uniform float ouvert = 0.0;
uniform float lueur = 1.0;  // Quelque chose brille derrière.
varying vec3 ici;

void vertex() {
	ici = VERTEX;
}

float hasard(float x) {
	return fract(sin(x * 12.9898) * 43758.5453);
}

void fragment() {
	float x = UV.x + 0.12 * sin(UV.y * 0.9 - TIME * 3.0);
	float col = floor(x * 1.7);
	float dans = fract(x * 1.7);
	float vite = 5.5 + 3.0 * hasard(col);
	float chute = UV.y - TIME * vite;
	vec3 c = mix(vec3(0.22, 0.62, 0.94), vec3(0.4, 0.8, 1.0), step(0.5, hasard(col + 3.0)));
	c = mix(c, vec3(0.13, 0.5, 0.88), step(0.8, hasard(floor(chute * 0.22) + col * 7.0)) * step(0.15, dans));
	float t = fract(chute * 0.17 + hasard(col + 9.0));
	float trait = step(0.62, t) * step(0.2 + 0.3 * (1.0 - t), dans) * step(dans, 0.8 - 0.25 * (1.0 - t));
	float bas = ici.y + 0.35 * sin(x * 2.3 + TIME * 6.0) + 0.25 * sin(x * 5.1 - TIME * 8.0);
	float ecume = step(bas, 0.75);
	float arete = step(abs(ici.y - haut + 0.25 + 0.12 * sin(x * 3.0 + TIME * 4.0)), 0.16);
	// La lueur du trésor, une tache d'or qui respire devant l'entrée.
	vec2 g = (ici.xy - vec2(0.0, grotte.y * 0.42)) / vec2(grotte.x * 0.8, grotte.y * 0.5);
	float or_ = lueur * step(length(g) + 0.12 * sin(x * 4.0 + TIME * 2.0), 0.72 + 0.14 * sin(TIME * 2.2));
	c = mix(c, vec3(1.0, 0.8, 0.3), or_ * 0.82 * (1.0 - ouvert));
	c = mix(c, vec3(1.0, 0.95, 0.68), lueur * step(length(g) + 0.1 * sin(x * 3.0 - TIME * 2.6), 0.4) * 0.9 * (1.0 - ouvert));
	float blanc = max(max(trait, ecume), arete);
	c = mix(c, vec3(0.96, 1.0, 1.0), blanc);
	float bord = demi + 0.2 - abs(UV.x) + 0.16 * sin(UV.y * 2.1 - TIME * 9.0);
	if (bord < 0.12) {
		discard;
	}
	ALBEDO = pow(c, vec3(2.2));
	ALPHA = mix(0.93, 0.16 + 0.35 * blanc, ouvert);
}
