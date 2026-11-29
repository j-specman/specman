package classman.sequencediagram.editor;

import classman.common.model.v001.PositionModel_V001;
import classman.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.sequencediagram.render.NoteArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * The dragging of one note over the diagram. It changes the position in the model as the mouse moves and can put it
 * back. A note without a position stands in the column of the layout, depending on the notes before it which have
 * none either: so on the first move all of them get the position they have, and only the dragged note changes after
 * that.
 */
class NoteDrag implements DiagramGesture {
  private final SequenceNoteModel_V001 note;
  private final List<SequenceNoteModel_V001> notes;
  private final SequenceDiagramLayout startLayout;
  private final Point2D pressedAt;
  private final Rectangle2D startFrame;
  private Map<SequenceNoteModel_V001, PositionModel_V001> positionsBefore;

  /** @param startLayout the diagram before the drag
   * @param notes the notes of the diagram */
  NoteDrag(SequenceNoteModel_V001 note, List<SequenceNoteModel_V001> notes, Point2D pressedAt,
           SequenceDiagramLayout startLayout) {
    this.note = note;
    this.notes = notes;
    this.pressedAt = pressedAt;
    this.startLayout = startLayout;
    this.startFrame = startLayout.areaOf(note).frame;
  }

  @Override
  public boolean hasMoved() { return positionsBefore != null; }

  /** Puts the note where it is when the mouse is at the given point, but not left of or above the top left corner of
   * the diagram, which is at (0, 0). */
  @Override
  public void to(Point2D at) {
    freeze();
    note.position = new PositionModel_V001(
      Math.max(0, (int) Math.round(startFrame.getX() + at.getX() - pressedAt.getX())),
      Math.max(0, (int) Math.round(startFrame.getY() + at.getY() - pressedAt.getY())));
  }

  /** Puts everything back where it was before the first move. */
  @Override
  public void cancel() {
    if (positionsBefore != null) {
      positionsBefore.forEach((placed, position) -> placed.position = position);
      positionsBefore = null;
    }
  }

  private void freeze() {
    if (positionsBefore != null) {
      return;
    }
    positionsBefore = new LinkedHashMap<>();
    for (SequenceNoteModel_V001 placed : notes) {
      positionsBefore.put(placed, placed.position);
      NoteArea area = startLayout.areaOf(placed);
      if (placed.position == null && area != null) {
        placed.position = new PositionModel_V001((int) Math.round(area.frame.x), (int) Math.round(area.frame.y));
      }
    }
  }
}
