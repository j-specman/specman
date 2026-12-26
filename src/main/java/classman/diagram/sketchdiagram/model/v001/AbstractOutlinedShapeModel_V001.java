package classman.diagram.sketchdiagram.model.v001;

import classman.model.v001.shared.StyleProperty_V001;

import java.util.Set;

/** A shape with an outline: a box or an ellipse. */
public abstract class AbstractOutlinedShapeModel_V001 extends AbstractShapeModel_V001 {
    /** Never null, the standard outline is one without any part set. */
    public OutlineModel_V001 outline = new OutlineModel_V001();

    protected AbstractOutlinedShapeModel_V001(int x, int y, int width) {
        super(x, y, width);
    }

    @Override
    public Set<StyleProperty_V001> styleProperties() {
        return StyleProperty_V001.ALL;
    }
}
