package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.FontLayouters;
import classman.diagram.common.render.NoteBoxLayout;
import classman.diagram.common.render.NoteContent;
import classman.diagram.common.render.NoteLayouter;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.NOTE_COLUMN_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.NOTE_STACK_GAP;

/**
 * Gives the notes their place. A note with a position stands where the source says. The others stand in a column right
 * of everything else, including the notes with a position, one below the other in source order from the top.
 */
class NotePlacer {
    private final FontLayouters<NoteLayouter> layouters;

    /** @param measurer the measurer of the diagram, which gives one for the font of each note */
    NotePlacer(TextMeasurer measurer, ChangePalette palette) {
        this.layouters = new FontLayouters<>(measurer, (fontMeasurer, font) -> new NoteLayouter(fontMeasurer, palette, font));
    }

    /** @param covered the area of the lifelines and messages, null if the diagram has none */
    PlacedNotes place(List<SequenceNoteModel_V001> notes, Rectangle2D.Double covered) {
        List<NoteBoxLayout> layouts = new ArrayList<>();
        Rectangle2D.Double area = covered;
        for (SequenceNoteModel_V001 note : notes) {
            NoteBoxLayout layout = layouters.of(note.style).layout(contentOf(note));
            layouts.add(layout);
            if (note.position != null) {
                area = BoxGeometry.union(area, layout.coveredAt(note.position.x, note.position.y));
            }
        }
        double columnX = area == null ? 0 : area.getMaxX() + NOTE_COLUMN_GAP;
        double nextStackY = 0;
        List<AbstractSceneElement> elements = new ArrayList<>();
        List<NoteArea> areas = new ArrayList<>();
        for (int i = 0; i < notes.size(); i++) {
            SequenceNoteModel_V001 note = notes.get(i);
            NoteBoxLayout layout = layouts.get(i);
            double x = note.position != null ? note.position.x : columnX;
            double y = note.position != null ? note.position.y : nextStackY;
            if (note.position == null) {
                nextStackY += layout.height + NOTE_STACK_GAP;
                area = BoxGeometry.union(area, layout.coveredAt(x, y));
            }
            elements.addAll(layout.placedAt(x, y));
            areas.add(new NoteArea(note, new Rectangle2D.Double(x, y, layout.width, layout.height),
                layout.textAreaAt(x, y)));
        }
        return new PlacedNotes(elements, areas, area);
    }

    private NoteContent contentOf(SequenceNoteModel_V001 note) {
        return new NoteContent(note.text, note.textChange, note.change, note.isRemoved(), note.width,
            NoteLayouter.standardColors(note.style.fill, note.style.lineColor, note.style.textColor));
    }
}
