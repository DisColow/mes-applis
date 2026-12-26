shader_type spatial;
render_mode unshaded, shadows_disabled;
uniform int genre = 0;  // 0 et 1 : facettes, 2 : BD, 3 : jouet, 4 : voxel
uniform vec3 fond : source_color = vec3(0.1, 0.3, 0.4);
uniform vec3 clair : source_color = vec3(0.4, 0.7, 0.8);
uniform vec3 eclat : source_color = vec3(1.0);
varying vec3 w;

float alea(vec2 p) { return fract(sin(dot(p, vec2(12.9898, 78.233))) * 43758.5453); }
float bruit(vec2 p) {
	vec2 i = floor(p);
	vec2 f = fract(p);
	f = f * f * (3.0 - 2.0 * f);
	return mix(mix(alea(i), alea(i + vec2(1, 0)), f.x), mix(alea(i + vec2(0, 1)), alea(i + vec2(1, 1)), f.x), f.y);
}

void vertex() { w = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz; }

void fragment() {
	vec2 p = w.xz;
	if (genre == 4) { p = floor(p) + 0.5; }
	float n = 0.5 * bruit(p * 0.18 + TIME * 0.12) + 0.5 * bruit(p * 0.31 - TIME * 0.15);
	float f = pow(1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0), 2.0);
	vec3 c = mix(fond, clair, clamp(f * 0.8 + n * 0.45, 0.0, 1.0));
	if (genre == 2) {
		c = mix(fond, clair, step(0.5, n));
		c = mix(c, eclat, step(0.93, sin((n + p.y * 0.03) * 34.0)));
	} else if (genre == 4) {
		c = mix(fond, clair, floor(n * 5.0) / 4.0);
		c = mix(c, eclat, step(0.985, alea(p + floor(TIME * 1.5))));
	} else {
		c = mix(c, eclat, smoothstep(0.68, 0.74, n) * (genre == 1 ? 0.9 : 0.4));
	}
	ALBEDO = c;
}
