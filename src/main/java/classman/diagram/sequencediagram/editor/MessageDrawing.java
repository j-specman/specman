package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** The drawing of a message from one lifeline to another with the mouse: where it started, where the mouse is, and
 * which other lifeline it would end at. */
class MessageDrawing implements NewMessageDrawing {
  private final SequenceDiagramModel_V001 model;
  private final MessageKind_V001 kind;
  private final LifelineArea from;
  private final Point2D pressedAt;
  private final double tolerance;
  private final FragmentBarrier barrier;
  private final ActivationArea returnTarget;
  private Point2D at;
  private LifelineArea target;
  private SequenceDiagramLayout layout;

  /** @param model the diagram, which tells the lifelines that have ended and take no more messages, and those which a
   * message has touched, so that a create can't end at them
   * @param tolerance how far from the line of a lifeline the mouse may be to be at it
   * @param barrier the sides of the fragment around the arrow, which the line doesn't pass
   * @param returnTarget the bar a return ends at, see {@link ReturnTarget}; null for any other kind of message */
  MessageDrawing(SequenceDiagramModel_V001 model, MessageKind_V001 kind, LifelineArea from, Point2D pressedAt,
                 double tolerance, FragmentBarrier barrier, ActivationArea returnTarget) {
    this.model = model;
    this.kind = kind;
    this.from = from;
    this.pressedAt = pressedAt;
    this.tolerance = tolerance;
    this.barrier = barrier;
    this.returnTarget = returnTarget;
    this.at = pressedAt;
  }

  @Override
  public MessageKind_V001 kind() { return kind; }

  @Override
  public LifelineModel_V001 from() { return from.lifeline; }

  @Override
  public double y() { return pressedAt.getY(); }

  /** @return the lifeline the message would end at, null if the mouse is at none, or at the one it started at (a self
   * message is made with a tool of its own, by a click on a bar), or at one which has ended, or for a create at one
   * which a message has touched already */
  @Override
  public LifelineModel_V001 target() { return target != null ? target.lifeline : null; }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    this.layout = layout;
    at = point;
    LifelineArea hit = layout.areaAt(point, tolerance);
    boolean isTarget = hit != null && hit.lifeline != from.lifeline && !model.isEnded(hit.lifeline.id)
      && barrier.reaches(hit.centerX())
      && (returnTarget == null || hit.lifeline.id != null && hit.lifeline.id.equals(returnTarget.activation.lifelineId))
      && (kind != MessageKind_V001.CREATE || !model.isTouched(hit.lifeline.id));
    target = isTarget ? hit : null;
  }

  /** @return the line from the lifeline the message starts at to the x of the mouse, horizontal like the message will be,
   * and stopped at the side of the fragment if the mouse is further out */
  @Override
  public Line2D line() {
    return new Line2D.Double(from.centerX(), pressedAt.getY(), barrier.clamp(at.getX()), pressedAt.getY());
  }

  /** @return the frame around the head of the lifeline the message would end at, and around the bar it would end at,
   * none if there is none */
  @Override
  public List<Rectangle2D> frames() {
    if (target == null) {
      return List.of();
    }
    List<Rectangle2D> frames = new ArrayList<>(List.of(target.head));
    Rectangle2D bar = kind == MessageKind_V001.RETURN ? returnTarget.bar
      : endsAtBar() ? BarMarks.framedBar(layout, target.lifeline.id, barrier.y(), startsNested()) : null;
    if (bar != null) {
      frames.add(bar);
    }
    return frames;
  }

  /** @return the new bars which the message would get, as ghosts: at the end if no bar is there or a nested one is
   * started, and at the start if none runs there; none for what the message doesn't end at a bar */
  @Override
  public List<Rectangle2D> ghostBars() {
    if (target == null || kind == MessageKind_V001.RETURN) {
      return List.of();
    }
    List<Rectangle2D> ghosts = new ArrayList<>();
    Rectangle2D start = BarMarks.ghostBar(layout, from.lifeline.id, from.centerX(), barrier.y(), false);
    if (start != null) {
      ghosts.add(start);
    }
    Rectangle2D end = endsAtBar()
      ? BarMarks.ghostBar(layout, target.lifeline.id, target.centerX(), barrier.y(), startsNested()) : null;
    if (end != null) {
      ghosts.add(end);
    }
    return ghosts;
  }

  private boolean endsAtBar() {
    return !kind.endsAtMiddleOfLifeline();
  }

  private boolean startsNested() {
    return kind == MessageKind_V001.MESSAGE;
  }
}
