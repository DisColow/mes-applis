shader_type spatial;
render_mode unshaded, shadows_disabled, fog_disabled, cull_back;
// Tout ce qui entoure le monde : le carton, la table, le sous-sol. C'est immense, et toujours derrière le reste : chaque
// morceau est donc dessiné juste avant la distance où la caméra s'arrête de voir, rangé par couches (UV2.y), la plus
// haute devant. Rien n'est coupé, et le jeu n'a pas à regarder plus loin qu'avant.
// UV2.x : 0 = image, 1 = carton, 2 = impression, 3 = uni, 4 = prairie, 5 = ampoule, 6 = table.
uniform sampler2D planche : source_color, filter_linear_mipmap;
uniform sampler2D taches : repeat_enable, filter_linear_mipmap;
uniform float loin = 420.0;
uniform vec3 ampoule = vec3(0.0, 600.0, 0.0);
uniform vec3 brume : source_color = vec3(0.95, 0.85, 0.68);
uniform float noye = 0.0;  // 1 : la caméra est sous l'eau, tout est bleu.
uniform vec4 boite = vec4(-156.0, -380.0, 505.0, 60.0);  // x et z du coin, puis de l'autre coin.
varying vec3 monde;
varying vec2 quoi;

vec3 lineaire(vec3 c) {
	return mix(pow((c + vec3(0.055)) * (1.0 / 1.055), vec3(2.4)), c * (1.0 / 12.92), lessThan(c, vec3(0.04045)));
}

void vertex() {
	monde = (MODEL_MATRIX * vec4(VERTEX, 1.0)).xyz;
	quoi = UV2;
	COLOR.rgb = lineaire(COLOR.rgb);
	vec4 p = PROJECTION_MATRIX * (MODELVIEW_MATRIX * vec4(VERTEX, 1.0));
	vec4 f = PROJECTION_MATRIX * vec4(0.0, 0.0, -loin * (0.995 - 0.0015 * UV2.y), 1.0);
	p.z = f.z / f.w * p.w;
	POSITION = p;
}

void fragment() {
	int k = int(quoi.x + 0.5);
	vec3 vers = monde - CAMERA_POSITION_WORLD;
	float d = length(vers);
	vers /= d;
	vec3 c = COLOR.rgb;
	float voile = 0.0;
	if (k == 0) {
		c *= texture(planche, UV).rgb;
	} else if (k == 1) {
		// Les fibres du papier, et les cannelures qu'on devine dessous. De loin, elles se fondent.
		float fibre = texture(taches, UV * vec2(0.012, 0.03)).r * 0.6 + texture(taches, UV * vec2(0.09, 0.13)).r * 0.4;
		float net = clamp(1.0 - fwidth(UV.x) * 1.1, 0.0, 1.0);
		c *= 0.86 + 0.26 * fibre;
		c *= 1.0 - 0.09 * net * smoothstep(0.2, 0.9, sin(UV.x * 3.1416));
		voile = 0.34;
	} else if (k == 2) {
		vec4 t = texture(planche, UV);
		if (t.a < 0.5) {
			discard;
		}
		c *= t.rgb;
		voile = 0.34;
	} else if (k == 4) {
		c *= 0.8 + 0.4 * texture(taches, monde.xz * 0.0093).r;
		voile = 0.6;
	} else if (k == 6) {
		vec2 e = max(boite.xy - monde.xz, monde.xz - boite.zw);  // L'ombre du carton sur la table.
		c *= texture(planche, UV).rgb * mix(0.42, 1.0, smoothstep(0.0, 130.0, length(max(e, vec2(0.0)))));
	}
	c = mix(c, brume, voile * smoothstep(60.0, 520.0, d));
	if (k != 5) {  // Le halo de l'ampoule déborde sur tout ce qui l'entoure.
		float a = max(dot(vers, normalize(ampoule - CAMERA_POSITION_WORLD)), 0.0);
		c += vec3(1.0, 0.72, 0.36) * (0.1 * pow(a, 10.0) + 0.55 * pow(a, 260.0)) * (k == 1 || k == 2 ? 0.35 : 1.0);
	}
	ALBEDO = mix(c, vec3(0.018, 0.2, 0.56), 0.93 * noye);
}
