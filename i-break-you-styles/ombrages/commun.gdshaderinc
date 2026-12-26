// Partagé par tous les styles : couleur par sommet, vent dans les feuilles, herbe qui s'écarte.
uniform float vent = 0.0;
uniform float densite = 0.0;  // 0 : pastel comme le prototype, 1 : couleurs très denses
uniform vec3 pied = vec3(0.0, -99.0, 0.0);
uniform vec3 amb_haut : source_color = vec3(0.5);
uniform vec3 amb_bas : source_color = vec3(0.3);
varying vec3 normale_monde;

vec3 lineaire(vec3 c) {
	return mix(pow((c + vec3(0.055)) * (1.0 / 1.055), vec3(2.4)), c * (1.0 / 12.92), lessThan(c, vec3(0.04045)));
}

vec3 souffle(vec3 v, mat4 m) {
	if (vent <= 0.0) {
		return v;
	}
	vec3 w = (m * vec4(v, 1.0)).xyz;
	float k = vent * max(v.y, 0.0);
	vec3 d = vec3(sin(TIME * 1.7 + w.x * 0.35 + w.z * 0.2) + 0.4 * sin(TIME * 4.1 + w.z), 0.0, 0.6 * cos(TIME * 1.3 + w.z * 0.4)) * k;
	vec3 e = w - pied;
	float p = 1.0 - smoothstep(0.3, 1.5, length(e.xz) + abs(pied.y) * 0.5);
	d.xz += normalize(e.xz + vec2(0.001)) * p * max(v.y, 0.0) * step(0.1, vent) * 1.2;
	d.y -= p * max(v.y, 0.0) * step(0.1, vent) * 0.6;
	return v + inverse(mat3(m)) * d;
}
