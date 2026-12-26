package classman.diagram.classdiagram.render;

import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxLayout;

import java.awt.geom.Rectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** A class or note box which is laid out: its size, its parts relative to its top left corner, and where the texts
 * are which the user can change. */
public class ClassBoxLayout extends BoxLayout {
    private final Map<String, Rectangle2D.Double> memberAreas;
    private final Map<TextKind, Rectangle2D.Double> textAreas;
    private final MemberLineAreas attributeLines;
    private final MemberLineAreas methodLines;
    private final TaggedValueAreas taggedValueRows;

    /**
     * @param memberAreas the lines of the attributes and methods which have an ID, relative to the top left corner of the box
     * @param outset how far the parts reach out of the box
     * @param textAreas where the texts are which the user can change in place, relative to the top left corner
     */
    public ClassBoxLayout(double width, double height, List<AbstractSceneElement> elements,
                          Map<String, Rectangle2D.Double> memberAreas, double outset,
                          Map<TextKind, Rectangle2D.Double> textAreas) {
        this(width, height, elements, memberAreas, outset, textAreas, MemberLineAreas.NONE, MemberLineAreas.NONE,
            TaggedValueAreas.NONE);
    }

    /**
     * @param attributeLines where the lines of the attributes are, which the user can change
     * @param methodLines where the lines of the methods are, which the user can change
     * @param taggedValueRows where the rows of the tagged values are, which the user can change
     */
    public ClassBoxLayout(double width, double height, List<AbstractSceneElement> elements,
                          Map<String, Rectangle2D.Double> memberAreas, double outset,
                          Map<TextKind, Rectangle2D.Double> textAreas, MemberLineAreas attributeLines,
                          MemberLineAreas methodLines,
                          TaggedValueAreas taggedValueRows) {
        super(width, height, elements, outset);
        this.memberAreas = Map.copyOf(memberAreas);
        this.textAreas = Map.copyOf(textAreas);
        this.attributeLines = attributeLines;
        this.methodLines = methodLines;
        this.taggedValueRows = taggedValueRows;
    }

    /** The areas of the attribute lines of the class, moved so that the top left corner of the box is at the given point. */
    public List<SceneTextArea> attributeTextAreasAt(ClassModel_V001 owner, double x, double y) {
        return attributeLines.textAreasAt(owner, x, y);
    }

    /** The areas of the method lines of the class, moved so that the top left corner of the box is at the given point. */
    public List<SceneTextArea> methodTextAreasAt(ClassModel_V001 owner, double x, double y) {
        return methodLines.textAreasAt(owner, x, y);
    }

    /** The areas of the tagged value rows of the class, moved so that the top left corner of the box is at the given point. */
    public List<SceneTextArea> taggedValueTextAreasAt(ClassModel_V001 owner, double x, double y) {
        return taggedValueRows.textAreasAt(owner, x, y);
    }

    /** The lines of the attributes and methods which have an ID, moved so that the top left corner of the box is at the given point. */
    public Map<String, Rectangle2D.Double> memberAreasAt(double x, double y) {
        Map<String, Rectangle2D.Double> placed = new LinkedHashMap<>();
        memberAreas.forEach((id, area) ->
            placed.put(id, new Rectangle2D.Double(area.x + x, area.y + y, area.width, area.height)));
        return placed;
    }

    /** The areas of the texts the user can change, moved so that the top left corner of the box is at the given point. */
    public Map<TextKind, Rectangle2D.Double> textAreasAt(double x, double y) {
        return moved(textAreas, x, y);
    }

    private static Map<TextKind, Rectangle2D.Double> moved(Map<TextKind, Rectangle2D.Double> areas, double x, double y) {
        Map<TextKind, Rectangle2D.Double> placed = new LinkedHashMap<>();
        areas.forEach((kind, area) ->
            placed.put(kind, new Rectangle2D.Double(area.x + x, area.y + y, area.width, area.height)));
        return placed;
    }
}
