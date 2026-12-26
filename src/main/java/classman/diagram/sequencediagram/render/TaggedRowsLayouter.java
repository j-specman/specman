package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.TaggedValueModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.MarkedText;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.TaggedValueRows;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextHighlighter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.TextWrapper;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.HEAD_PADDING_X;

/** Lays out the rows of the tagged values below the type of a lifeline head: one centered line for each, cut off
  * where it is wider than the head allows. */
final class TaggedRowsLayouter {
    private final TextMeasurer measurer;
    private final TextFont font;
    private final TextHighlighter highlighter;
    private final TextWrapper wrapper;

    TaggedRowsLayouter(TextMeasurer measurer, TextFont font, TextHighlighter highlighter, TextWrapper wrapper) {
        this.measurer = measurer;
        this.font = font;
        this.highlighter = highlighter;
        this.wrapper = wrapper;
    }

    /** @return the width of the widest row, 0 if there is none */
    double widestRow(List<MarkedText> rows) {
        double widest = 0;
        for (MarkedText row : rows) {
            widest = Math.max(widest, measurer.width(TextWrapper.oneLine(row.text()), false));
        }
        return widest;
    }

    /** @param rows the texts of the tagged values, see {@link TaggedValueRows#texts}
     * @param headWidth the width of the head
     * @param top the top of the first row
     * @param isMarked false for a lifeline which is veiled as a whole: its tagged values get no marks of their own
     * @param textColor the color of the texts, null for the default */
    TaggedRowsLayout layout(List<TaggedValueModel_V001> tags, List<MarkedText> rows, double headWidth, double top,
                            boolean isMarked, String textColor) {
        if (tags.isEmpty()) {
            return TaggedRowsLayout.NONE;
        }
        double contentWidth = headWidth - 2 * HEAD_PADDING_X;
        List<SceneText> texts = new ArrayList<>();
        List<AbstractSceneElement> backgrounds = new ArrayList<>();
        List<AbstractSceneElement> strikes = new ArrayList<>();
        Map<TaggedValueModel_V001, Rectangle2D.Double> areas = new LinkedHashMap<>();
        double rowTop = top;
        for (int i = 0; i < tags.size(); i++) {
            String line = wrapper.clip(TextWrapper.oneLine(rows.get(i).text()), contentWidth, false);
            SceneText text = new SceneText(headWidth / 2, rowTop + measurer.ascent(), line, false, TextAnchor.MIDDLE,
                measurer.width(line, false), textColor, font);
            texts.add(text);
            if (isMarked) {
                TaggedValueRows.mark(highlighter, tags.get(i), rows.get(i), List.of(text), backgrounds, strikes);
            }
            if (TaggedValueRows.isEditable(tags.get(i))) {
                areas.put(tags.get(i), new Rectangle2D.Double(HEAD_PADDING_X, rowTop, contentWidth, measurer.lineHeight()));
            }
            rowTop += measurer.lineHeight();
        }
        return new TaggedRowsLayout(texts, backgrounds, strikes, areas, rowTop - top);
    }
}
