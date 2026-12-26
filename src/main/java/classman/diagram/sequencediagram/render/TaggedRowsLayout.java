package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.SceneText;

import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Map;

/** The laid out rows of the tagged values of a lifeline head, relative to its top left corner. */
final class TaggedRowsLayout {
    static final TaggedRowsLayout NONE = new TaggedRowsLayout(List.of(), List.of(), List.of(), Map.of(), 0);

    final List<SceneText> texts;
    /** The marks which are drawn behind the texts. */
    final List<AbstractSceneElement> backgrounds;
    /** The lines through the rows of removed tagged values. */
    final List<AbstractSceneElement> strikes;
    /** The rows which the user can change, in the order they are shown. */
    final Map<TaggedValueModel_V001, Rectangle2D.Double> areas;
    /** The height of all rows together. */
    final double height;

    TaggedRowsLayout(List<SceneText> texts, List<AbstractSceneElement> backgrounds, List<AbstractSceneElement> strikes,
                     Map<TaggedValueModel_V001, Rectangle2D.Double> areas, double height) {
        this.texts = texts;
        this.backgrounds = backgrounds;
        this.strikes = strikes;
        this.areas = areas;
        this.height = height;
    }
}
