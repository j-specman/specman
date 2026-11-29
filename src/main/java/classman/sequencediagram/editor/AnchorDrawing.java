package classman.sequencediagram.editor;

import classman.common.model.v001.AbstractElementModel_V001;
import classman.sequencediagram.model.v001.SequenceNoteModel_V001;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.NoteArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.Set;

/** The drawing of an anchor line from a note to a lifeline or a message: where it started, where the mouse is, and what
 * it would end at. A target which the note is attached to already is no target. */
class AnchorDrawing implements ConnectionDrawing {
  private final NoteArea from;
  private final Set<String> attachedIds;
  private final double tolerance;
  private Point2D at;
  private AbstractElementModel_V001 target;
  private Rectangle2D targetFrame;

  /** @param attachedIds the IDs of what the note is attached to already
   * @param tolerance how far from a line or arrow the mouse may be to be at it */
  AnchorDrawing(NoteArea from, Point2D pressedAt, Set<String> attachedIds, double tolerance) {
    this.from = from;
    this.attachedIds = attachedIds;
    this.tolerance = tolerance;
    this.at = pressedAt;
  }

  SequenceNoteModel_V001 from() { return from.note; }

  /** @return the lifeline or message the line would end at, null if the mouse is at none */
  AbstractElementModel_V001 target() { return target; }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    at = point;
    target = null;
    targetFrame = null;
    if (layout.noteAreaAt(point, tolerance) != null) {
      return;
    }
    LifelineArea lifeline = layout.areaAt(point, tolerance);
    if (lifeline != null) {
      keepIfFree(lifeline.lifeline, lifeline.head);
      return;
    }
    MessageArea message = layout.messageAreaAt(point, tolerance);
    if (message != null) {
      keepIfFree(message.message, message.frame());
    }
  }

  private void keepIfFree(AbstractElementModel_V001 candidate, Rectangle2D frame) {
    if (candidate.id == null || !attachedIds.contains(candidate.id)) {
      target = candidate;
      targetFrame = frame;
    }
  }

  /** @return the line from the middle of the note to the mouse */
  @Override
  public Line2D line() {
    return new Line2D.Double(from.frame.getCenterX(), from.frame.getCenterY(), at.getX(), at.getY());
  }

  @Override
  public List<Rectangle2D> frames() {
    return targetFrame != null ? List.of(targetFrame) : List.of();
  }
}
