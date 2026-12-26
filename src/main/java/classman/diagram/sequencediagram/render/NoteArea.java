package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** Where a note is: its box, and the area of its text, for whoever has to find them with the mouse. */
public class NoteArea {
    public final SequenceNoteModel_V001 note;
    /** The box of the note without the frame of a change mark. */
    public final Rectangle2D.Double frame;
    public final Rectangle2D.Double textArea;

    public NoteArea(SequenceNoteModel_V001 note, Rectangle2D.Double frame, Rectangle2D.Double textArea) {
        this.note = note;
        this.frame = frame;
        this.textArea = textArea;
    }

    /** @return true if the point is in the box or at most the tolerance away from it */
    public boolean contains(Point2D point, double tolerance) {
        return new Rectangle2D.Double(frame.x - tolerance, frame.y - tolerance, frame.width + 2 * tolerance,
            frame.height + 2 * tolerance).contains(point);
    }
}
