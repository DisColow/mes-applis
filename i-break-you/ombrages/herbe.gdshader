shader_type spatial;
render_mode specular_disabled, cull_disabled;
#include "encre.gdshaderinc"
#include "prairie.gdshaderinc"
#include "camps.gdshaderinc"
// Une touffe rapetisse avant la limite où elle change de place : on ne la voit jamais apparaître.
uniform float portee = 42.0;
uniform float haut = 0.5;
uniform vec3 centre;
uniform vec3 heros;
varying float pointe;
varying float soleil;

void vertex() {
	vec3 pied = MODEL_MATRIX[3].xyz;
	pointe = clamp(VERTEX.y / haut, 0.0, 1.0);
	// Pied couleur du sol, pointe plus claire et plus dorée. Les fleurs (alpha 0) gardent leur couleur.
	vec3 sol = prairie(dense(INSTANCE_CUSTOM.rgb), pied.xz);
	COLOR.rgb = mix(dense(COLOR.rgb), sol * mix(vec3(0.72, 0.78, 0.74), vec3(1.55, 1.3, 1.0), pointe), COLOR.a);
	soleil = sous_nuage(pied.xz, TIME);
	float vole = volee(pied.xz);
	COLOR.rgb = vague(mix(COLOR.rgb, delavee(COLOR.rgb), vole), pied.xz);
	VERTEX *= (1.0 - 0.6 * vole) * (1.0 - smoothstep(portee * 0.65, portee, distance(pied.xz, centre.xz)));
	// Le vent passe par vagues ; l'herbe s'écarte sous les pieds du héros.
	vec3 p = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	float vague = sin(TIME * 1.6 + p.x * 0.35 + p.z * 0.22) + 0.5 * sin(TIME * 3.1 + p.x * 0.9 - p.z * 0.6);
	vec2 fuite = p.xz - heros.xz;
	float pres = smoothstep(1.3, 0.2, length(fuite)) * step(abs(heros.y - pied.y), 1.5);
	p.xz += (vec2(0.09, 0.05) * vague + normalize(fuite + vec2(0.001)) * 0.5 * pres) * pointe;
	p.y -= 0.3 * pres * pointe * haut;
	mat3 t = mat3(MODEL_MATRIX);  // Rotation et échelle uniforme : la transposée suffit pour revenir.
	VERTEX = transpose(t) * (p - pied) / dot(t[0], t[0]);
}

void fragment() {
	NORMAL = normalize((VIEW_MATRIX * vec4(0.0, 1.0, 0.0, 0.0)).xyz);  // Éclairée comme le sol, des deux côtés.
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	DIFFUSE_LIGHT += smoothstep(0.3, 0.52, ATTENUATION) * soleil * LIGHT_COLOR / PI;
}
