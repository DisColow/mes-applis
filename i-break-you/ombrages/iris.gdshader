shader_type canvas_item;
// L'écran se referme en rond, comme à la fin d'un vieux dessin animé.
uniform vec2 centre = vec2(0.5);  // En parts de l'écran.
uniform float rayon = 2.0;  // En hauteurs d'écran.
uniform float format = 1.78;
uniform vec4 encre : source_color = vec4(0.1, 0.07, 0.17, 1.0);
uniform vec4 bord : source_color = vec4(1.0, 0.8, 0.2, 1.0);

void fragment() {
	float d = length((UV - centre) * vec2(format, 1.0)) - rayon;
	float flou = max(fwidth(d), 0.0005);
	vec4 c = mix(bord, encre, smoothstep(0.012 - flou, 0.012 + flou, d));
	COLOR = vec4(c.rgb, smoothstep(-flou, flou, d));
}
