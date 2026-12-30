shader_type spatial;
render_mode unshaded, cull_disabled, shadows_disabled;
// Chacun tourne en rond autour de sa place, à son allure, et sa queue bat.
void vertex() {
	float n = float(INSTANCE_ID) * 1.7;
	float r = 1.2 + 0.7 * fract(n * 0.37);
	float t = TIME * (0.35 + 0.25 * fract(n * 0.61)) + n;
	VERTEX.x += sin(TIME * 9.0 + n) * 0.16 * smoothstep(0.05, 0.62, VERTEX.z);
	float a = -t;
	mat2 tour = mat2(vec2(cos(a), sin(a)), vec2(-sin(a), cos(a)));
	VERTEX.xz = tour * VERTEX.xz + vec2(cos(t), sin(t)) * r * vec2(-1.0, -1.0);
	VERTEX.y += 0.25 * sin(t * 1.7);
}
void fragment() {
	ALBEDO = pow(COLOR.rgb * mix(vec3(1.0), vec3(0.6, 0.85, 1.0), 0.45), vec3(2.2));
}
