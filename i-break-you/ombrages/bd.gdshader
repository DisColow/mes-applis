shader_type spatial;
render_mode specular_disabled;
#include "encre.gdshaderinc"

void vertex() {
	// Sous les tuiles, le mur : teinte du mur dans INSTANCE_CUSTOM, alpha du sommet = assombrissement.
	if (COLOR.a < 0.5) {
		COLOR.rgb = INSTANCE_CUSTOM.rgb * (1.0 - 3.0 * COLOR.a);
	}
	COLOR.rgb = dense(COLOR.rgb);
}

void fragment() {
	ALBEDO = COLOR.rgb;
	EMISSION = ALBEDO * teinte_ombre(NORMAL, INV_VIEW_MATRIX);
}

void light() {
	float l = clamp(dot(NORMAL, LIGHT), 0.0, 1.0) * ATTENUATION;
	// Liseré de lumière sur les contours tournés vers le soleil : il détache les formes du décor.
	float bord = smoothstep(0.62, 0.74, 1.0 - clamp(dot(NORMAL, VIEW), 0.0, 1.0)) * smoothstep(0.1, 0.5, l);
	DIFFUSE_LIGHT += (aplat(l, FRAGCOORD.xy, VIEWPORT_SIZE.y) + 0.45 * bord) * LIGHT_COLOR / PI;
}
