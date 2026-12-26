shader_type sky;
// Un ciel de bande dessinée : trois bandes nettes, un soleil plat et ses rayons.
uniform vec3 haut : source_color = vec3(0.12, 0.55, 0.95);
uniform vec3 milieu : source_color = vec3(0.35, 0.75, 1.0);
uniform vec3 horizon : source_color = vec3(1.0, 0.93, 0.62);
uniform vec3 soleil : source_color = vec3(1.0, 0.97, 0.88);
uniform vec3 vers_soleil = vec3(-0.5, 0.72, 0.45);

void sky() {
	float h = clamp(EYEDIR.y, 0.0, 1.0);
	vec3 s = normalize(vers_soleil);
	float a = clamp(dot(EYEDIR, s), 0.0, 1.0);
	vec3 c = mix(horizon, milieu, step(0.1, h));
	c = mix(c, haut, step(0.3, h));
	vec3 cote = normalize(cross(s, vec3(0.0, 1.0, 0.0)));
	float angle = atan(dot(EYEDIR, cross(cote, s)), dot(EYEDIR, cote));
	c = mix(c, soleil, 0.22 * step(0.0, sin(angle * 14.0)) * smoothstep(0.3, 0.95, a));
	COLOR = mix(c, soleil, step(0.985, a));
}
