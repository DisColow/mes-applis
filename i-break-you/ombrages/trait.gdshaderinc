// Trait d'encre : le même objet, un peu gonflé, vu de l'intérieur.
// La direction de gonflage, commune à tous les triangles d'un coin, est rangée par Formes dans UV et UV2.
uniform vec3 encre : source_color = vec3(0.07, 0.05, 0.12);
uniform float trait = 0.0035;

vec4 gonfle(vec3 sommet, vec3 dir, mat4 vue, mat4 projection) {
	vec4 v = vue * vec4(sommet, 1.0);
	v.xyz += normalize(mat3(vue) * dir + vec3(0.00001)) * clamp(-v.z * trait, 0.018, 0.16);
	return projection * v;
}
