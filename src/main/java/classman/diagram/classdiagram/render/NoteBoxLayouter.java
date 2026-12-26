package classman.diagram.classdiagram.render;

import classman.diagram.classdiagram.model.v001.NoteModel_V001;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.NoteBoxLayout;
import classman.diagram.common.render.NoteContent;
import classman.diagram.common.render.NoteLayouter;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextMeasurer;

import java.awt.geom.Rectangle2D;
import java.util.Map;

/** Lays out a note of a class diagram: the shared note layout with the colors of its style, as a box of the diagram. */
public class NoteBoxLayouter {
    private final NoteLayouter layouter;

    /** @param measurer measures texts in the font */
    public NoteBoxLayouter(TextMeasurer measurer, ChangePalette palette, TextFont font) {
        this.layouter = new NoteLayouter(measurer, palette, font);
    }

    public ClassBoxLayout layout(NoteModel_V001 model) {
        NoteContent content = new NoteContent(model.text, model.textChange, model.change, model.isRemoved(),
            model.width, NoteLayouter.standardColors(model.style.fill, model.style.lineColor, model.style.textColor));
        NoteBoxLayout note = layouter.layout(content);
        Map<TextKind, Rectangle2D.Double> textAreas = Map.of(TextKind.NOTE_TEXT, note.textAreaAt(0, 0));
        return new ClassBoxLayout(note.width, note.height, note.placedAt(0, 0), Map.of(), note.outset, textAreas);
    }
}
