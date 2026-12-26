shader_type canvas_item;
// Fonds des dialogues : la partie en cours assombrie, ou un décor plein écran pour les gros plans.

uniform int genre = 0;
uniform vec4 clair : source_color = vec4(1.0);
uniform vec4 sombre : source_color = vec4(0.0, 0.0, 0.0, 1.0);
uniform float t = 0.0; // Avance par pas de 1/12 s, comme les dessins.
uniform float force = 1.0;
uniform vec2 taille = vec2(1280.0, 720.0);

float hasard(vec2 p) {
	p = fract(p * vec2(0.1031, 0.1030));
	p += dot(p, p.yx + 33.33);
	return fract((p.x + p.y) * p.x);
}

float bruit(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(hasard(i), hasard(i + vec2(1.0, 0.0)), f.x), mix(hasard(i + vec2(0.0, 1.0)), hasard(i + vec2(1.0, 1.0)), f.x), f.y);
}

float points(vec2 p, float pas, float r) {
	p = mat2(vec2(0.707, 0.707), vec2(-0.707, 0.707)) * p / pas;
	return smoothstep(r + 0.06, r - 0.06, length(fract(p) - 0.5));
}

void fragment() {
	vec2 p = UV * taille;
	vec2 c = p - taille * vec2(0.5, 0.42);
	vec4 col;
	if (genre == 0) {
		float bas = clamp(UV.y * 1.15 - 0.2, 0.0, 1.0);
		float trame = points(p, 17.0, bas * 0.62);
		col = vec4(sombre.rgb, (0.34 + 0.3 * trame) * force);
	} else if (genre == 1) {
		float a = atan(c.y, c.x) / 6.28318 * 18.0 + t * 0.55;
		float r = smoothstep(0.47, 0.5, abs(fract(a) - 0.5) * 2.0);
		col = mix(sombre, clair, r);
		col.rgb = mix(col.rgb, clair.rgb * 1.08, points(p, 24.0, 0.5 - length(c) / 1500.0) * 0.4);
	} else if (genre == 2) {
		float a = atan(c.y, c.x) * 38.0;
		float h = hasard(vec2(floor(a), floor(t * 12.0)));
		float d = length(c * vec2(0.75, 1.0)) / 520.0;
		float l = smoothstep(0.5, 0.42, abs(fract(a) - 0.5)) * step(0.35 + h * 0.75, d);
		col = mix(clair, sombre, clamp(l + d * 0.22, 0.0, 1.0));
		col.rgb = mix(col.rgb, sombre.rgb, points(p, 20.0, d * 0.34) * 0.75);
	} else if (genre == 3) {
		vec2 q = p / 150.0;
		float n = bruit(q + t * 0.12) * 0.55 + bruit(q * 2.3 - t * 0.09) * 0.28 + bruit(q * 6.0) * 0.17;
		n += length(c) / 1700.0;
		float marche = floor(n * 6.0) / 5.0;
		col = mix(clair, sombre, clamp(marche, 0.0, 1.0));
		col.rgb *= 0.93 + 0.1 * bruit(p * 0.6);
		col.rgb = mix(col.rgb, sombre.rgb * 0.6, smoothstep(0.035, 0.0, abs(fract(n * 6.0) - 0.03)) * 0.55);
	} else {
		vec2 g = abs(fract(p / 60.0 + vec2(0.0, t * 0.12)) - 0.5);
		float l = step(0.475, max(g.x, g.y));
		col = mix(clair, sombre, l * 0.8 + 0.35 * step(0.5, fract((p.x + p.y) / 480.0 - t * 0.1)));
		col.rgb = mix(col.rgb, sombre.rgb, points(p, 18.0, length(c) / 1500.0));
	}
	COLOR = col;
}
