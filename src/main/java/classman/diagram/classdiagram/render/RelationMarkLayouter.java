package classman.diagram.classdiagram.render;

import classman.diagram.common.render.StyleColors;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.LineMarks;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.AssociationRelationModel_V001;
import classman.model.v001.shared.ChangeModel_V001;

import java.awt.geom.Point2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.STROKE;
import static classman.diagram.common.render.DiagramStyle.VEILED_LINE;
import static classman.diagram.common.render.DiagramStyle.WHITE;

/**
 * Makes the change marks of a relation. An added or removed relation gets a thick line in the color of the change
 * set under its own line. A removed one is veiled, with a cross on its line and a label which is struck through.
 * Texts which a change set changed get a colored background. The marks of the texts of an added or removed relation
 * are not shown.
 */
public class RelationMarkLayouter {
    private final TextHighlighter highlighter;
    private final ChangePalette palette;

    public RelationMarkLayouter(TextMeasurer measurer, ChangePalette palette) {
        this.highlighter = new TextHighlighter(measurer, palette);
        this.palette = palette;
    }

    /** The color of the line and the marks at its ends: the own one, or the usual stroke color, veiled for a removed
     * relation. */
    public String lineColor(AbstractRelationModel_V001 relation) {
        return new StyleColors(relation.style.fill, relation.style.lineColor, relation.style.textColor, null, STROKE, VEILED_LINE).line(relation.isRemoved());
    }

    /** The color inside the triangle of an inheritance or implementation: the strong color of the change set if it
     * added or removed the relation, since the thick line below would be hidden by a white triangle. */
    public String triangleFill(AbstractRelationModel_V001 relation) {
        return relation.change == null ? WHITE : palette.strong(relation.change.changeSet);
    }

    /** What goes below the line of the relation. */
    public List<AbstractSceneElement> underlay(AbstractRelationModel_V001 relation, List<Point2D.Double> path,
                                               RelationTexts texts) {
        List<AbstractSceneElement> underlay = new ArrayList<>();
        ChangeModel_V001 change = relation.change;
        if (change == null) {
            underlay.addAll(textMarks(relation, texts));
            return underlay;
        }
        underlay.add(LineMarks.thickLine(path, palette.strong(change.changeSet)));
        underlay.addAll(highlighter.wholeHighlights(change.changeSet, texts.labelLines));
        return underlay;
    }

    /** What goes above the line and the texts of the relation: the strike through the label, and the cross. */
    public List<AbstractSceneElement> overlay(AbstractRelationModel_V001 relation, RelationTexts texts,
                                              Point2D.Double crossCenter) {
        List<AbstractSceneElement> overlay = new ArrayList<>();
        if (relation.isRemoved()) {
            overlay.addAll(highlighter.strikes(texts.labelLines));
            overlay.addAll(LineMarks.cross(crossCenter));
        }
        return overlay;
    }

    private List<SceneRectangle> textMarks(AbstractRelationModel_V001 relation, RelationTexts texts) {
        List<SceneRectangle> marks = new ArrayList<>();
        if (relation instanceof AssociationRelationModel_V001 association) {
            marks.addAll(highlighter.changeHighlights(association.fromMultiplicityChange, association.fromMultiplicity,
                listOf(texts.fromMultiplicity)));
            marks.addAll(highlighter.changeHighlights(association.toMultiplicityChange, association.toMultiplicity,
                listOf(texts.toMultiplicity)));
        }
        marks.addAll(highlighter.changeHighlights(relation.labelChange, relation.label, texts.labelLines));
        return marks;
    }

    private List<SceneText> listOf(SceneText text) {
        return text == null ? List.of() : List.of(text);
    }
}
