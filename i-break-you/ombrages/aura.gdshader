shader_type spatial;
render_mode unshaded, cull_disabled, depth_draw_never, shadows_disabled;

// Bouclier d'air devant le héros en sprint : un bord d'encre claire et des traits qui filent vers l'arrière.
uniform vec3 teinte : source_color = vec3(0.6, 0.92, 1.0);
uniform float force = 0.0;
varying float recul;

void vertex() {
	recul = VERTEX.z + 1.0;  // 0 à la pointe, 1 au bord.
}

void fragment() {
	float ang = UV.x * 25.0;
	float pas = floor(ang);
	float hasard = fract(sin(pas * 12.9898) * 43758.5453);
	float trait_ = step(0.55, fract(recul * 1.6 - TIME * (2.2 + hasard) + hasard)) * step(0.3, abs(fract(ang) - 0.5) * 2.0);
	float bord = smoothstep(0.45, 1.0, 1.0 - abs(dot(normalize(NORMAL), normalize(VIEW))));
	float pointe = 1.0 - smoothstep(0.0, 0.35, recul);
	ALBEDO = mix(teinte, vec3(1.0), pointe * 0.6);
	ALPHA = force * clamp(bord * 0.6 + trait_ * 0.55 + pointe * 0.5 + 0.2, 0.0, 0.92) * (1.0 - smoothstep(0.85, 1.0, recul));
}
