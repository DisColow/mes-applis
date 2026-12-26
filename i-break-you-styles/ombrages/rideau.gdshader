shader_type canvas_item;
// L'ancien style s'ouvre en rond sur le nouveau, avec un liseré de couleur.
uniform float ouverture = 0.0;
uniform float forme = 1.7;
uniform vec4 lisere : source_color = vec4(1.0);

void fragment() {
	float d = length((UV - 0.5) * vec2(forme, 1.0));
	float r = ouverture * (0.5 * length(vec2(forme, 1.0)) + 0.06);
	COLOR = mix(texture(TEXTURE, UV), lisere, step(d, r + 0.02 * step(0.001, ouverture)));
	COLOR.a = step(r, d);
}
