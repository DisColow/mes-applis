// Trait d'encre : le même objet, un peu gonflé, vu de l'intérieur.
// La direction de gonflage, commune à tous les triangles d'un coin, est rangée par Formes dans UV et UV2.
uniform vec3 encre : source_color = vec3(0.07, 0.05, 0.12);
uniform float trait = 0.0035;
uniform float efface = 1.0;

vec4 gonfle(vec3 sommet, vec3 dir, mat4 vue, mat4 projection) {
	vec4 v = vue * vec4(sommet, 1.0);
	// Il s'efface entre 60 et 110 m : au-delà, Finesse ne le dessine plus.
	float gros = clamp(-v.z * trait, 0.018, 0.16) * (1.0 - efface * smoothstep(60.0, 110.0, -v.z));
	v.xyz += normalize(mat3(vue) * dir + vec3(0.00001)) * gros;
	return projection * v;
}
