shader_type spatial;
render_mode unshaded, cull_front, shadows_disabled, depth_draw_never;
// Sans profondeur, il passe après tout ce qui est opaque : ce qu'il cache n'est pas calculé, et il ne fait plus d'ombre (sinon,
// chaque objet serait dessiné deux fois dans les ombres). Priorité basse : l'eau et les vitres se dessinent par-dessus.
#include "trait.gdshaderinc"

void vertex() {
	POSITION = gonfle(VERTEX, vec3(UV, UV2.x), MODELVIEW_MATRIX, PROJECTION_MATRIX);
}

void fragment() {
	ALBEDO = encre;
}
