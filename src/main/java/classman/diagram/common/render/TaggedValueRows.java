package classman.diagram.common.render;

import classman.model.v001.shared.ChangeType_V001;
import classman.model.v001.shared.TaggedValueModel_V001;

import java.util.ArrayList;
import java.util.List;

/** What every diagram kind shows of its tagged values: one row {key=value} for each, marked if a change set added,
 * removed or changed it. */
public final class TaggedValueRows {

    private TaggedValueRows() {
    }

    /** @return one text for each tagged value, {key=value}, or {key} if it has no value. The marks of a tagged value
     * which is added or removed are ignored. */
    public static List<MarkedText> texts(List<TaggedValueModel_V001> taggedValues) {
        List<MarkedText> texts = new ArrayList<>();
        for (TaggedValueModel_V001 tag : taggedValues) {
            boolean hasTextMarks = tag.change == null;
            MarkedText text = new MarkedText().append("{").append(tag.key, hasTextMarks ? tag.keyChange : null);
            if (tag.value != null && !tag.value.isEmpty()) {
                text.append("=").append(tag.value, hasTextMarks ? tag.valueChange : null);
            }
            texts.add(text.append("}"));
        }
        return texts;
    }

    /** @return true if the user can change the row of the tagged value: one which a change set has removed has no row
     * to change */
    public static boolean isEditable(TaggedValueModel_V001 tag) {
        return tag.change == null || tag.change.type != ChangeType_V001.REMOVED;
    }

    /** Marks a row: an added tagged value is marked, a removed one keeps its text and has a line through it, the text
     * marks of any other one cover the changed parts.
     * @param backgrounds receives the marks which are drawn behind the text
     * @param overlays receives the line through a removed row */
    public static void mark(TextHighlighter highlighter, TaggedValueModel_V001 tag, MarkedText text,
                            List<SceneText> lines, List<AbstractSceneElement> backgrounds,
                            List<AbstractSceneElement> overlays) {
        if (tag.change == null) {
            backgrounds.addAll(highlighter.highlights(text, lines));
            return;
        }
        backgrounds.addAll(highlighter.wholeHighlights(tag.change.changeSet, lines));
        if (tag.change.type == ChangeType_V001.REMOVED) {
            overlays.addAll(highlighter.strikes(lines));
        }
    }
}
