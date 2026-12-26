package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ResizeSide;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The dragging of the left or right side of a note, which gives it a width of its own. The opposite side stays where
 * it is, so dragging the left side moves the note too. The note doesn't get narrower than its layout allows, which is
 * the widest word of its text. A note which is resized has a position afterwards, see {@link NotePositionFreezer}. */
class NoteResize implements DiagramGesture {
  private final SequenceNoteModel_V001 note;
  private final ResizeSide side;
  private final Rectangle2D startFrame;
  private final double minimumWidth;
  private final NotePositionFreezer freezer;
  private final Integer widthBefore;

  /** @param startLayout the diagram before the drag
   * @param minimumWidth the width below which the note can't be made, in units of the diagram */
  NoteResize(SequenceNoteModel_V001 note, ResizeSide side, SequenceDiagramLayout startLayout, double minimumWidth,
             NotePositionFreezer freezer) {
    this.note = note;
    this.side = side;
    this.startFrame = startLayout.areaOf(note).frame;
    this.minimumWidth = minimumWidth;
    this.freezer = freezer;
    this.widthBefore = note.width;
  }

  @Override
  public boolean hasMoved() { return freezer.isFrozen(); }

  /** Gives the note the width which puts the dragged side where the mouse is, but not so far left that the note
   * crosses the left edge of the diagram, which is at x = 0. */
  @Override
  public void to(Point2D at) {
    freezer.freeze();
    long left = Math.round(startFrame.getMinX());
    long right = Math.round(startFrame.getMaxX());
    long width = side == ResizeSide.RIGHT ? Math.round(at.getX() - left) : Math.min(right, Math.round(right - at.getX()));
    int newWidth = (int) Math.max(width, Math.ceil(minimumWidth));
    note.width = newWidth;
    if (side == ResizeSide.LEFT) {
      note.position = new PositionModel_V001((int) (right - newWidth), note.position.y);
    }
  }

  /** Puts the width and all positions back as they were before the first move. */
  @Override
  public void cancel() {
    freezer.restore();
    note.width = widthBefore;
  }
}
