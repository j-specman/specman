package classman.diagram.common.render;

import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.model.v001.shared.TextChangeModel_V001;

import java.util.List;

/** What every diagram kind shows of a stereotype: a row of text with angle brackets above the name, which is marked
 * if the stereotype is added, removed or changed. */
public final class StereotypeRow {
    /** What is drawn in front of and behind the text, which the user doesn't type. */
    public static final String PREFIX = "<<";
    public static final String SUFFIX = ">>";

    private StereotypeRow() {
    }

    /** @return the text with the angle brackets */
    public static String bracketed(String text) {
        return PREFIX + text + SUFFIX;
    }

    /** @return the look of the configuration which the stereotype refers to, null if it doesn't refer to one, or the
     * host doesn't know it */
    public static StereotypeLook lookOf(String stereotype, StereotypeResolver resolver) {
        if (!StereotypeReference_V001.isReference(stereotype)) {
            return null;
        }
        return resolver.lookOf(StereotypeReference_V001.nameOf(stereotype));
    }

    /** @param look what {@link #lookOf} found for the stereotype
     * @return the text of the row with its angle brackets, null if there is nothing to show: no stereotype, or one
     * which refers to a configuration without a label. A reference to a configuration which the host doesn't know is
     * shown as written, {@code <<:Name>>} */
    public static String text(String stereotype, StereotypeLook look) {
        if (stereotype == null) {
            return null;
        }
        if (StereotypeReference_V001.isReference(stereotype) && look != null) {
            return look.label.isEmpty() ? null : bracketed(look.label);
        }
        return bracketed(stereotype);
    }

    /** @return the backgrounds of the row: an added or removed stereotype is marked as a whole, the text mark of any
     * other one covers the whole text */
    public static List<SceneRectangle> backgrounds(TextHighlighter highlighter, ChangeModel_V001 elementChange,
                                                   TextChangeModel_V001 textChange, List<SceneText> lines) {
        if (elementChange == null) {
            return highlighter.wholeHighlights(textChange, lines);
        }
        return highlighter.wholeHighlights(elementChange.changeSet, lines);
    }

    /** @return the line through the row of a removed stereotype, which keeps its text; none for any other */
    public static List<SceneLine> strikes(TextHighlighter highlighter, ChangeModel_V001 elementChange,
                                          List<SceneText> lines) {
        if (elementChange != null && elementChange.type == ChangeType_V001.REMOVED) {
            return highlighter.strikes(lines);
        }
        return List.of();
    }

    /** @param look what {@link #lookOf} found for the stereotype
     * @return the icon of the configuration which the stereotype refers to, null if there is none. A reference to a
     * configuration which the host doesn't know gets an icon which says so. */
    public static VectorImage iconOf(String stereotype, StereotypeLook look) {
        if (!StereotypeReference_V001.isReference(stereotype)) {
            return null;
        }
        return look != null ? look.icon : ProblemIcon.get();
    }

    /** Puts the icon in the height of the first line of the name, right of its longest line, so that it can be seen to
     * belong to the whole name.
     * @param nameCenteringWidth the width in which the name is centered
     * @param top the top of the first line of the name
     * @param size the width and height of the icon
     * @return the icon in the scene */
    public static SceneVectorImage iconRightOfName(VectorImage icon, List<SceneText> nameLines,
                                                   double nameCenteringWidth, double top, double size) {
        double nameRight = nameCenteringWidth / 2;
        for (SceneText line : nameLines) {
            nameRight = Math.max(nameRight, line.left() + line.width);
        }
        return new SceneVectorImage(nameRight + DiagramStyle.STEREOTYPE_ICON_GAP, top, size, size, icon);
    }

    /** @return the background of the icon of a stereotype which is added or changed, marked like its text; none for
     * any other */
    public static List<SceneRectangle> iconBackgrounds(ChangePalette palette, ChangeModel_V001 elementChange,
                                                       TextChangeModel_V001 textChange, SceneVectorImage icon) {
        String changeSet = elementChange != null ? elementChange.changeSet
            : textChange != null ? textChange.changeSet : null;
        if (changeSet == null) {
            return List.of();
        }
        return List.of(new SceneRectangle(icon.x - DiagramStyle.HIGHLIGHT_MARGIN, icon.y,
            icon.width + 2 * DiagramStyle.HIGHLIGHT_MARGIN, icon.height, palette.strong(changeSet), null,
            DiagramStyle.STROKE_WIDTH).keepingVisible());
    }

    /** @return the line through the icon of a removed stereotype; none for any other */
    public static List<SceneLine> iconStrikes(ChangeModel_V001 elementChange, SceneVectorImage icon) {
        if (elementChange == null || elementChange.type != ChangeType_V001.REMOVED) {
            return List.of();
        }
        double y = icon.y + icon.height / 2;
        return List.of(new SceneLine(icon.x - 1, y, icon.x + icon.width + 1, y, false, DiagramStyle.STRIKE_COLOR,
            DiagramStyle.STRIKE_WIDTH));
    }
}
