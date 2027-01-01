package classman.diagram.common.render;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.ChangeModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.ELLIPSIS;
import static classman.diagram.common.render.DiagramStyle.FRAME_REACH;
import static classman.diagram.common.render.DiagramStyle.LINK_HULL_MARGIN;
import static classman.diagram.common.render.DiagramStyle.LINK_ICON_GAP;
import static classman.diagram.common.render.DiagramStyle.LINK_ICON_SIZE;
import static classman.diagram.common.render.DiagramStyle.LINK_NAME_MAX_LINES;
import static classman.diagram.common.render.DiagramStyle.LINK_NAME_WIDTH;
import static classman.diagram.common.render.DiagramStyle.LINK_PADDING;
import static classman.diagram.common.render.DiagramStyle.TEXT_COLOR;
import static classman.diagram.common.render.DiagramStyle.VEILED_MARKED_TEXT;

/**
 * Lays out one link: the icon of its stereotype with the name below it, centered. The name is wrapped at a fixed width
 * and cut off with an ellipsis if it is too long. An added or removed link gets a frame in the color of its change set;
 * a removed one has a faded icon and a struck name.
 */
public class LinkLayouter {
    private static final double VEILED_ICON_OPACITY = 0.5;

    private final TextMeasurer measurer;
    private final TextWrapper wrapper;
    private final ChangePalette palette;
    private final TextHighlighter highlighter;
    private final TextFont font;
    private final LinkTargets targets;

    /** @param measurer measures texts in the font */
    public LinkLayouter(TextMeasurer measurer, ChangePalette palette, TextFont font) {
        this(measurer, palette, font, LinkTargets.ANY);
    }

    /** @param targets tells which diagrams exist: a link to one which does not shows the problem icon */
    public LinkLayouter(TextMeasurer measurer, ChangePalette palette, TextFont font, LinkTargets targets) {
        this.targets = targets;
        this.measurer = measurer;
        this.font = font;
        this.wrapper = new TextWrapper(measurer);
        this.palette = palette;
        this.highlighter = new TextHighlighter(measurer, palette);
    }

    public LinkBoxLayout layout(LinkModel_V001 link) {
        List<String> lines = nameLines(link.displayName());
        double nameWidth = lines.stream().mapToDouble(line -> measurer.width(line, false)).max().orElse(0);
        double width = Math.max(LINK_ICON_SIZE, nameWidth) + 2 * LINK_PADDING;
        double height = 2 * LINK_PADDING + LINK_ICON_SIZE + LINK_ICON_GAP + lines.size() * measurer.lineHeight();
        ChangeModel_V001 change = link.change;
        boolean isRemoved = link.isRemoved();

        List<AbstractSceneElement> mark = new ArrayList<>();
        if (change != null) {
            mark.add(ChangeFrame.around(width, height, palette.strong(change.changeSet)));
        }
        List<SceneText> placed = placedLines(lines, width, isRemoved);
        List<AbstractSceneElement> drawn = new ArrayList<>();
        drawn.add(icon(link, width, isRemoved));
        if (isRemoved) {
            drawn.addAll(highlighter.wholeHighlights(change.changeSet, placed));
        }
        drawn.addAll(placed);
        if (isRemoved) {
            drawn.addAll(highlighter.strikes(placed));
        }
        return new LinkBoxLayout(width, height, mark, drawn, hullOf(width, height, nameWidth),
            change == null ? 0 : FRAME_REACH);
    }

    /** The icon from the top of the box down to the name, and the name from there to the bottom, each with its air on
     * both sides: the shape of what the user sees, which is narrower than the box where the name is wider than the icon. */
    private static List<Rectangle2D.Double> hullOf(double width, double height, double nameWidth) {
        double iconBottom = LINK_PADDING + LINK_ICON_SIZE + LINK_ICON_GAP;
        double iconWidth = LINK_ICON_SIZE + 2 * LINK_HULL_MARGIN;
        double textWidth = nameWidth + 2 * LINK_HULL_MARGIN;
        return List.of(
            new Rectangle2D.Double((width - iconWidth) / 2, 0, iconWidth, iconBottom),
            new Rectangle2D.Double((width - textWidth) / 2, iconBottom, textWidth, height - iconBottom));
    }

    private SceneVectorImage icon(LinkModel_V001 link, double width, boolean isRemoved) {
        SceneVectorImage icon = new SceneVectorImage((width - LINK_ICON_SIZE) / 2, LINK_PADDING, LINK_ICON_SIZE,
            LINK_ICON_SIZE, targets.isBroken(link) ? ProblemIcon.get() : DiagramKindIcons.ofLink(link.stereotype));
        return isRemoved ? icon.faded(VEILED_ICON_OPACITY) : icon;
    }

    private List<SceneText> placedLines(List<String> lines, double width, boolean isRemoved) {
        String textColor = isRemoved ? VEILED_MARKED_TEXT : TEXT_COLOR;
        List<SceneText> placed = new ArrayList<>();
        double lineTop = LINK_PADDING + LINK_ICON_SIZE + LINK_ICON_GAP;
        for (String line : lines) {
            placed.add(new SceneText(width / 2, lineTop + measurer.ascent(), line, false, TextAnchor.MIDDLE,
                measurer.width(line, false), textColor, font));
            lineTop += measurer.lineHeight();
        }
        return placed;
    }

    /** The name in lines which fit into the width of a name, at most as many as a name may have. Whatever does not fit
     * is replaced by an ellipsis. */
    private List<String> nameLines(String name) {
        List<String> wrapped = wrapper.wrap(name, LINK_NAME_WIDTH, LINK_NAME_WIDTH, false);
        boolean isCutOff = wrapped.size() > LINK_NAME_MAX_LINES;
        List<String> lines = new ArrayList<>(isCutOff ? wrapped.subList(0, LINK_NAME_MAX_LINES) : wrapped);
        for (int i = 0; i < lines.size(); i++) {
            boolean isLastOfCutOff = isCutOff && i == lines.size() - 1;
            lines.set(i, fitted(lines.get(i), isLastOfCutOff));
        }
        return lines;
    }

    private String fitted(String line, boolean mustEndWithEllipsis) {
        if (!mustEndWithEllipsis && measurer.width(line, false) <= LINK_NAME_WIDTH) {
            return line;
        }
        String kept = line;
        while (!kept.isEmpty() && measurer.width(kept + ELLIPSIS, false) > LINK_NAME_WIDTH) {
            kept = kept.substring(0, kept.length() - 1);
        }
        return kept.stripTrailing() + ELLIPSIS;
    }
}
