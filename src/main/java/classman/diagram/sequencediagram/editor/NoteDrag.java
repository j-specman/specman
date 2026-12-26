package classman.diagram.sequencediagram.editor;

import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/**
 * The dragging of one note over the diagram. It changes the position in the model as the mouse moves and can put it
 * back. The other notes keep their places, see {@link NotePositionFreezer}.
 */
class NoteDrag implements DiagramGesture {
  private final SequenceNoteModel_V001 note;
  private final NotePositionFreezer freezer;
  private final Point2D pressedAt;
  private final Rectangle2D startFrame;

  /** @param startLayout the diagram before the drag */
  NoteDrag(SequenceNoteModel_V001 note, Point2D pressedAt, SequenceDiagramLayout startLayout,
           NotePositionFreezer freezer) {
    this.note = note;
    this.pressedAt = pressedAt;
    this.startFrame = startLayout.areaOf(note).frame;
    this.freezer = freezer;
  }

  @Override
  public boolean hasMoved() { return freezer.isFrozen(); }

  /** Puts the note where it is when the mouse is at the given point, but not left of the left side of the diagram, which
   * is at x=0. Above the top it may stand: a note can be put over the heads of the lifelines, at a negative y. */
  @Override
  public void to(Point2D at) {
    freezer.freeze();
    note.position = new PositionModel_V001(
      Math.max(0, (int) Math.round(startFrame.getX() + at.getX() - pressedAt.getX())),
      (int) Math.round(startFrame.getY() + at.getY() - pressedAt.getY()));
  }

  /** Puts everything back where it was before the first move. */
  @Override
  public void cancel() {
    freezer.restore();
  }
}
