shader_type spatial;
render_mode unshaded, cull_disabled;
// Une cascade de bande dessinée : trois aplats qui descendent, et de l'écume en bas.
void fragment() {
	float x = UV.x * 7.0;
	float col = floor(x);
	float vite = 0.55 + 0.25 * fract(sin(col * 12.9) * 43.7);
	float t = fract(UV.y * 1.4 - TIME * vite + col * 0.37);
	vec3 c = mix(vec3(0.3, 0.72, 0.98), vec3(0.45, 0.84, 1.0), mod(col, 2.0));
	c = mix(c, vec3(0.88, 0.98, 1.0), step(0.72, t) * step(0.18, fract(x)) * step(fract(x), 0.82));
	c = mix(c, vec3(0.95, 0.99, 1.0), step(0.93 + 0.03 * sin(UV.x * 30.0 + TIME * 5.0), UV.y));
	ALBEDO = pow(c, vec3(2.2));
}
