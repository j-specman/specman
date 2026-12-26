package classman.diagram.classdiagram.render;

import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Where the lines of the attributes, or of the methods, of a class are, relative to the top left corner of its box,
 * which the user can double click to change them. The line of a member which wraps covers all its rows. A class
 * without members of the kind has one blank line, which stands for a member which doesn't exist yet: its key is null.
 */
public class MemberLineAreas {
    public static final MemberLineAreas NONE = new MemberLineAreas(TextKind.ATTRIBUTE_LINE, Map.of(), Map.of());

    private final TextKind kind;
    private final Map<AbstractMemberModel_V001, Rectangle2D.Double> lines;
    private final Map<AbstractMemberModel_V001, Rectangle2D.Double> textBoxes;

    /** @param kind {@link TextKind#ATTRIBUTE_LINE} or {@link TextKind#METHOD_LINE}
     * @param lines the members in the order they are shown, the key null stands for the blank line
     * @param textBoxes the box around the text of each member, where a line which is attached to it ends */
    public MemberLineAreas(TextKind kind, Map<AbstractMemberModel_V001, Rectangle2D.Double> lines,
                           Map<AbstractMemberModel_V001, Rectangle2D.Double> textBoxes) {
        this.kind = kind;
        this.lines = Collections.unmodifiableMap(new LinkedHashMap<>(lines));
        this.textBoxes = Collections.unmodifiableMap(new LinkedHashMap<>(textBoxes));
    }

    /** The text areas of the lines, moved so that the top left corner of the box is at the given point. */
    public List<SceneTextArea> textAreasAt(ClassModel_V001 owner, double x, double y) {
        List<SceneTextArea> areas = new ArrayList<>();
        for (Map.Entry<AbstractMemberModel_V001, Rectangle2D.Double> line : lines.entrySet()) {
            Rectangle2D.Double area = line.getValue();
            Rectangle2D.Double box = textBoxes.get(line.getKey());
            areas.add(new SceneTextArea(owner, kind,
                new Rectangle2D.Double(area.x + x, area.y + y, area.width, area.height), line.getKey(),
                box == null ? null : new Rectangle2D.Double(box.x + x, box.y + y, box.width, box.height)));
        }
        return areas;
    }
}
