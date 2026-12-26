package classman.diagram.common.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import java.util.Set;

/** Base of everything which is drawn in a diagram on its own: classes, relations and notes. */
public abstract class AbstractDiagramElementModel_V001 extends AbstractElementModel_V001 {
    /** The look of the element. Never null, the standard look is a style without any part. Which parts an element can
     * have depends on its kind, see {@link StyleProperty_V001}: classes and notes all of them, relations all but the
     * fill. The others keep the standard style. */
    public ElementStyleModel_V001 style = new ElementStyleModel_V001();

    /** @return the parts of the style which the element can have, none for an element which has no style yet */
    public Set<StyleProperty_V001> styleProperties() {
        return Set.of();
    }
}
