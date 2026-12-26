shader_type sky;
uniform vec3 haut : source_color;
uniform vec3 milieu : source_color;
uniform vec3 horizon : source_color;
uniform vec3 soleil : source_color;
uniform vec3 vers_soleil;
uniform float halo = 0.5;
uniform int genre = 0;

void sky() {
	float h = clamp(EYEDIR.y, 0.0, 1.0);
	float a = clamp(dot(EYEDIR, normalize(vers_soleil)), 0.0, 1.0);
	vec3 c = mix(horizon, milieu, smoothstep(0.0, 0.22, h));
	c = mix(c, haut, smoothstep(0.15, 0.75, h));
	if (genre == 2) {  // BD : bandes nettes et rayons
		c = mix(horizon, milieu, step(0.1, h));
		c = mix(c, haut, step(0.3, h));
		vec3 cote = normalize(cross(normalize(vers_soleil), vec3(0.0, 1.0, 0.0)));
		float ang = atan(dot(EYEDIR, cross(cote, normalize(vers_soleil))), dot(EYEDIR, cote));
		c = mix(c, soleil, 0.22 * step(0.0, sin(ang * 14.0)) * smoothstep(0.3, 0.95, a));
		c = mix(c, soleil, step(0.985, a));
	} else if (genre == 4) {  // Voxel : soleil carré
		vec3 s = normalize(vers_soleil);
		vec3 u = normalize(cross(s, vec3(0.0, 1.0, 0.0)));
		vec3 v = cross(u, s);
		vec2 q = abs(vec2(dot(EYEDIR, u), dot(EYEDIR, v)));
		c = mix(c, soleil, 0.35 * step(max(q.x, q.y), 0.15) * step(0.0, dot(EYEDIR, s)));
		c = mix(c, soleil, step(max(q.x, q.y), 0.1) * step(0.0, dot(EYEDIR, s)));
	} else {
		c += soleil * (pow(a, 6.0) * 0.35 + pow(a, 60.0) * 0.6) * halo;
		c = mix(c, soleil * 1.2, smoothstep(0.9975, 0.9985, a));
	}
	COLOR = c;
}
