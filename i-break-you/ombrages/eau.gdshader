shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled;
// L'eau des rivières et des lacs, en aplats de bande dessinée : trois bleus selon la profondeur,
// des reflets dessinés au pinceau qui dérivent avec le courant, et un liseré d'écume sur la rive.
// UV.x : la profondeur en mètres ; UV2 : le courant.
uniform sampler2D taches : filter_linear_mipmap, repeat_enable;
varying vec3 ici;
varying vec2 flux;

void vertex() {
	ici = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	flux = UV2;
}

float reflet(vec2 p) {
	return texture(taches, p).r;
}

void fragment() {
	float d = UV.x;
	if (d < 0.0) {
		discard;
	}
	vec2 p = ici.xz;
	float vite = length(flux);
	// Le motif avance avec le courant, puis repart : deux copies décalées se relaient pour cacher le saut.
	vec2 q = p + vec2(0.0, p.x * 0.35);
	vec2 va = vite > 0.05 ? flux * 1.5 : vec2(0.35, 0.2);
	float t1 = fract(TIME * 0.16);
	float t2 = fract(TIME * 0.16 + 0.5);
	float m = abs(t1 * 2.0 - 1.0);
	vec2 e = vec2(0.085, 0.17);
	float a = mix(reflet((q - va * t1 * 6.0) * e), reflet((q - va * t2 * 6.0) * e + 0.37), m);
	float b = mix(reflet((q.yx - va.yx * t1 * 6.0) * 0.13 + 0.2), reflet((q.yx - va.yx * t2 * 6.0) * 0.13 + 0.7), m);
	b += 0.04 * sin(TIME * 0.9 + p.x * 0.3);
	float onde = a + b;
	float fond = d + (a - 0.5) * 0.9;
	vec3 c = mix(vec3(0.5, 0.9, 0.95), vec3(0.24, 0.7, 0.96), step(0.7, fond));
	c = mix(c, vec3(0.13, 0.5, 0.88), step(2.4, fond));
	float brille = smoothstep(1.33, 1.36, onde);
	c = mix(c, vec3(0.62, 0.9, 1.0), smoothstep(1.12, 1.15, onde) * 0.55);
	c = mix(c, vec3(0.97, 1.0, 1.0), brille);
	// L'écume respire le long de la rive ; un courant rapide en est couvert.
	float vague = 0.13 + 0.07 * sin(TIME * 1.7 + (p.x + p.y) * 0.45) + 0.16 * (b - 0.5);
	float ecume = step(d, vague) + step(vague + 0.16, d) * step(d, vague + 0.23);
	ecume = max(ecume, step(1.0, smoothstep(1.7, 2.6, vite) * 0.55 + onde * 0.6));
	c = mix(c, vec3(0.97, 1.0, 1.0), clamp(ecume, 0.0, 1.0));
	ALBEDO = pow(c, vec3(2.2));
	ALPHA = clamp(mix(0.5, 0.8, smoothstep(0.0, 3.5, d)) + 0.35 * max(brille, ecume), 0.0, 0.95);
	if (!FRONT_FACING) {  // Vue d'en dessous : un plafond clair qui danse.
		ALBEDO = pow(mix(vec3(0.45, 0.86, 1.0), vec3(0.95, 1.0, 1.0), smoothstep(1.02, 1.06, onde)), vec3(2.2));
		ALPHA = 0.7;
	}
}
