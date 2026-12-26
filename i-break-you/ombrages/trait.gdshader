shader_type spatial;
render_mode unshaded, cull_front, shadows_disabled;
#include "trait.gdshaderinc"

void vertex() {
	POSITION = gonfle(VERTEX, vec3(UV, UV2.x), MODELVIEW_MATRIX, PROJECTION_MATRIX);
}

void fragment() {
	ALBEDO = encre;
}
