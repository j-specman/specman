package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.sketchdiagram.model.v001.IconModel_V001;
import classman.diagram.sketchdiagram.render.IconProblem;

import java.awt.geom.Point2D;

/** The tool tip over an icon which shows the problem icon: it says which meta tag or stereotype is missing or has no
 * picture. */
final class IconProblemTip {
    private final SketchDiagramEditing editing;
    private final EditorTexts texts;

    IconProblemTip(SketchDiagramEditing editing, EditorTexts texts) {
        this.editing = editing;
        this.texts = texts;
    }

    /** @return the text for the point of the diagram, null if there is no icon with a problem */
    String at(Point2D at) {
        IconModel_V001 icon = editing.iconAt(at);
        if (icon == null) {
            return null;
        }
        return switch (editing.problemOf(icon)) {
            case NONE -> null;
            case UNKNOWN -> texts.get("icon.problem.unknown") + ": " + icon.iconName;
            case WITHOUT_ICON -> texts.get("icon.problem.withouticon") + ": " + icon.iconName;
        };
    }
}
