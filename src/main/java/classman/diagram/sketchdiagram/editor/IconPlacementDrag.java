package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.GridSnap;
import classman.diagram.common.editor.shape.PlacementDrag;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.common.render.shape.ShapeLayouter;

/** The pulling open of a new icon. It doesn't get smaller than the least size of a shape without text. */
final class IconPlacementDrag extends PlacementDrag {
    private final IconModel_V001 icon;

    IconPlacementDrag(IconModel_V001 icon, GridSnap snap) {
        super(icon.x, icon.y, snap);
        this.icon = icon;
    }

    @Override
    protected void place(int wantedWidth, int wantedHeight) {
        int least = (int) ShapeLayouter.LEAST_EMPTY_SIZE;
        icon.width = Math.max(wantedWidth, least);
        icon.height = Math.max(wantedHeight, least);
    }
}
