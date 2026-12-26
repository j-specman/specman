package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The drawing of a lost message with the tool for it: it starts at the lifeline where the mouse was pressed and ends in a
 * dot where the mouse is let go, on free ground. It is asynchronous, so its start gets a bar if none runs there, which is
 * shown as a ghost. */
class LostMessageDrawing implements NewMessageDrawing {
  private final LifelineArea from;
  private final Point2D pressedAt;
  private final double tolerance;
  private final FragmentBarrier barrier;
  private Point2D at;
  private SequenceDiagramLayout layout;
  private boolean isDotPlaced;

  /** @param tolerance how far from the line of a lifeline the mouse may be to be at it
   * @param barrier the sides of the fragment around the arrow, which the line and the dot don't pass */
  LostMessageDrawing(LifelineArea from, Point2D pressedAt, double tolerance, FragmentBarrier barrier) {
    this.from = from;
    this.pressedAt = pressedAt;
    this.tolerance = tolerance;
    this.barrier = barrier;
    this.at = pressedAt;
  }

  @Override
  public MessageKind_V001 kind() { return MessageKind_V001.ASYNC; }

  @Override
  public LifelineModel_V001 from() { return from.lifeline; }

  @Override
  public double y() { return pressedAt.getY(); }

  @Override
  public LifelineModel_V001 target() { return null; }

  @Override
  public boolean isAccepted() { return isDotPlaced; }

  /** @return the x of the dot: where the mouse is, as far from the lifeline as the least distance at least, on the side
   * where the mouse is, null if the dot has no place */
  @Override
  public Integer openEndX() {
    return isDotPlaced ? OpenEndDrag.placeOf(from.centerX(), at.getX() - from.centerX(), 1) : null;
  }

  /** The dot has a place where the mouse is on free ground: not at a lifeline, not too near the one the message leaves,
   * inside of the fragment if the message is in one. */
  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    this.layout = layout;
    at = point;
    boolean isFarEnough = Math.abs(point.getX() - from.centerX()) >= MessageArea.MIN_OPEN_END_DISTANCE;
    isDotPlaced = isFarEnough && layout.areaAt(point, tolerance) == null && barrier.reaches(point.getX());
  }

  @Override
  public Line2D line() {
    return new Line2D.Double(from.centerX(), pressedAt.getY(), barrier.clamp(at.getX()), pressedAt.getY());
  }

  @Override
  public List<Rectangle2D> frames() {
    return List.of();
  }

  @Override
  public List<Rectangle2D> ghostBars() {
    if (!isDotPlaced) {
      return List.of();
    }
    Rectangle2D ghost = BarMarks.ghostBar(layout, from.lifeline.id, from.centerX(), barrier.y(), false);
    return ghost == null ? List.of() : List.of(ghost);
  }
}
