package classman.diagram.classdiagram.model.v001;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.StyleProperty_V001;

import java.util.Set;

/** Base of the elements which are boxes with a place and a width: classes and notes. */
public abstract class AbstractBoxModel_V001 extends AbstractDiagramElementModel_V001 {
    /** Null if the source gives no position, the layout places the box then. */
    public PositionModel_V001 position;
    /** Null if the content decides about the width. The height is always computed. */
    public Integer width;

    @Override
    public Set<StyleProperty_V001> styleProperties() {
        return StyleProperty_V001.ALL;
    }
}
