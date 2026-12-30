shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled, depth_draw_never;
// Un rond dans l'eau : un trait blanc qui s'amincit en s'élargissant. COLOR.a : ce qu'il lui reste à vivre.
void fragment() {
	float d = length(UV - 0.5) * 2.0;
	float large = 0.05 + 0.2 * COLOR.a;
	float trait_ = step(1.0 - large, d) * step(d, 1.0) + 0.6 * step(0.55, d) * step(d, 0.55 + large * 0.5) * step(0.35, COLOR.a);
	if (trait_ < 0.1) {
		discard;
	}
	ALBEDO = vec3(0.93, 0.99, 1.0);
	ALPHA = clamp(trait_ * COLOR.a * 1.3, 0.0, 0.9);
}
