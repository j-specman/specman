package classman.diagram.classdiagram.render;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.TaggedValueModel_V001;

import java.awt.geom.Rectangle2D;

/** Where a text of a diagram element is drawn: the area the user can double click to change it. */
public class SceneTextArea {
    public final AbstractDiagramElementModel_V001 element;
    public final TextKind kind;
    /** Exactly where the text is. For a placeholder where the text would be. */
    public final Rectangle2D.Double area;
    /** The attribute or method of the class if the text is a line of one, null for the blank line of a class without
     * members of the kind and for all other texts. */
    public final AbstractMemberModel_V001 member;
    /** The box around the text of the attribute or method if the text is a line of one, which is as wide as the text and
     * where a line which is attached to it ends; null for all other texts. */
    public final Rectangle2D.Double attachArea;
    /** The tagged value of the class if the text is a tagged value, null for all other texts. */
    public final TaggedValueModel_V001 taggedValue;
    /** True if the element doesn't have the text yet: the area is where it would stand, so that the user can create it. */
    public final boolean placeholder;

    public SceneTextArea(AbstractDiagramElementModel_V001 element, TextKind kind, Rectangle2D.Double area) {
        this(element, kind, area, null, null, null, false);
    }

    public SceneTextArea(AbstractDiagramElementModel_V001 element, TextKind kind, Rectangle2D.Double area,
                         AbstractMemberModel_V001 member) {
        this(element, kind, area, member, null, null, false);
    }

    public SceneTextArea(AbstractDiagramElementModel_V001 element, TextKind kind, Rectangle2D.Double area,
                         AbstractMemberModel_V001 member, Rectangle2D.Double attachArea) {
        this(element, kind, area, member, attachArea, null, false);
    }

    public SceneTextArea(AbstractDiagramElementModel_V001 element, TextKind kind, Rectangle2D.Double area,
                         TaggedValueModel_V001 taggedValue) {
        this(element, kind, area, null, null, taggedValue, false);
    }

    private SceneTextArea(AbstractDiagramElementModel_V001 element, TextKind kind, Rectangle2D.Double area,
                          AbstractMemberModel_V001 member, Rectangle2D.Double attachArea,
                          TaggedValueModel_V001 taggedValue, boolean placeholder) {
        this.element = element;
        this.kind = kind;
        this.area = area;
        this.member = member;
        this.attachArea = attachArea;
        this.taggedValue = taggedValue;
        this.placeholder = placeholder;
    }

    /** @return the place of a text which the element doesn't have yet */
    public static SceneTextArea placeholder(AbstractDiagramElementModel_V001 element, TextKind kind,
                                            Rectangle2D.Double area) {
        return new SceneTextArea(element, kind, area, null, null, null, true);
    }

    /** The area where a double click counts as one on the text: the text, and for short texts a margin around it. */
    public Rectangle2D hitArea() {
        double padding = kind.hitPadding;
        return new Rectangle2D.Double(area.x - padding, area.y - padding,
            area.width + 2 * padding, area.height + 2 * padding);
    }
}
