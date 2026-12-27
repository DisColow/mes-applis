// Le look bande dessinée, partagé par tout ce qui est en 3D : aplats, trame de points, couleurs denses.
uniform float densite = 0.6;  // 0 : pastel, 1 : couleurs très denses
uniform vec3 ombre : source_color = vec3(0.5, 0.54, 0.78);

uniform vec3 ombre_basse : source_color = vec3(0.6, 0.46, 0.6);

// L'ombre n'est pas grise : bleue vers le ciel, plus chaude vers le sol.
vec3 teinte_ombre(vec3 normale, mat4 vers_monde) {
	return mix(ombre_basse, ombre, clamp((vers_monde * vec4(normale, 0.0)).y * 0.6 + 0.6, 0.0, 1.0));
}

vec3 dense(vec3 c) {
	vec3 l = mix(pow((c + vec3(0.055)) * (1.0 / 1.055), vec3(2.4)), c * (1.0 / 12.92), lessThan(c, vec3(0.04045)));
	return mix(c, l, densite);
}

// Deux aplats, et une trame de points d'imprimerie entre les deux. Même taille de point sur tous les écrans.
float aplat(float l, vec2 pixel, float haut) {
	vec2 p = mat2(vec2(0.7071, 0.7071), vec2(-0.7071, 0.7071)) * pixel * (80.0 / haut);
	float point = length(fract(p) - 0.5);
	float plein = smoothstep(0.36, 0.4, l);
	float points = smoothstep(point - 0.06, point + 0.06, clamp((l - 0.04) * 2.0, 0.0, 0.72));
	return max(plein, points * step(0.04, l));
}
