package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The drawing of a found message with the tool for it: it starts in a dot where the mouse was pressed, on free
 * ground, and is dragged to the lifeline it ends at. It is asynchronous, so it ends in the bar which runs there, or in a new
 * one, which is shown as a ghost. */
class FoundMessageDrawing implements NewMessageDrawing {
  private final SequenceDiagramModel_V001 model;
  private final Point2D pressedAt;
  private final double tolerance;
  private final FragmentBarrier barrier;
  private Point2D at;
  private LifelineArea target;
  private SequenceDiagramLayout layout;

  /** @param model the diagram, which tells the lifelines that have ended and take no more messages
   * @param tolerance how far from the line of a lifeline the mouse may be to be at it
   * @param barrier the sides of the fragment around the arrow, which the line doesn't pass */
  FoundMessageDrawing(SequenceDiagramModel_V001 model, Point2D pressedAt, double tolerance, FragmentBarrier barrier) {
    this.model = model;
    this.pressedAt = pressedAt;
    this.tolerance = tolerance;
    this.barrier = barrier;
    this.at = pressedAt;
  }

  @Override
  public MessageKind_V001 kind() { return MessageKind_V001.ASYNC; }

  @Override
  public LifelineModel_V001 from() { return null; }

  @Override
  public double y() { return pressedAt.getY(); }

  @Override
  public LifelineModel_V001 target() { return target != null ? target.lifeline : null; }

  /** @return the x of the dot: where it was pressed, but not closer to the lifeline than the least distance, on the side
   * where it was pressed, null if the drawing has no target */
  @Override
  public Integer openEndX() {
    return target == null ? null
      : OpenEndDrag.placeOf(target.centerX(), pressedAt.getX() - target.centerX(), -1);
  }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    this.layout = layout;
    at = point;
    LifelineArea hit = layout.areaAt(point, tolerance);
    boolean isTarget = hit != null && !model.isEnded(hit.lifeline.id) && barrier.reaches(hit.centerX());
    target = isTarget ? hit : null;
  }

  @Override
  public Line2D line() {
    return new Line2D.Double(pressedAt.getX(), pressedAt.getY(), barrier.clamp(at.getX()), pressedAt.getY());
  }

  @Override
  public List<Rectangle2D> frames() {
    if (target == null) {
      return List.of();
    }
    List<Rectangle2D> frames = new ArrayList<>(List.of(target.head));
    Rectangle2D bar = BarMarks.framedBar(layout, target.lifeline.id, barrier.y(), false);
    if (bar != null) {
      frames.add(bar);
    }
    return frames;
  }

  @Override
  public List<Rectangle2D> ghostBars() {
    if (target == null) {
      return List.of();
    }
    Rectangle2D ghost = BarMarks.ghostBar(layout, target.lifeline.id, target.centerX(), barrier.y(), false);
    return ghost == null ? List.of() : List.of(ghost);
  }
}
