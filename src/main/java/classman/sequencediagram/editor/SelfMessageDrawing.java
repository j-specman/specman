package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.LifelineArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Line2D;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;

/** The click of the tool for a synchronous message from a bar to itself: it is made if the mouse is still on the bar
 * when it is let go. Until then the bar is framed, and the nested bar which the message would start is shown as a ghost. */
class SelfMessageDrawing implements NewMessageDrawing {
  private final LifelineArea lifeline;
  private final ActivationArea bar;
  private final Point2D pressedAt;
  private boolean isOnBar = true;

  /** @param bar the bar which was pressed, the one the message leaves from */
  SelfMessageDrawing(LifelineArea lifeline, ActivationArea bar, Point2D pressedAt) {
    this.lifeline = lifeline;
    this.bar = bar;
    this.pressedAt = pressedAt;
  }

  @Override
  public MessageKind_V001 kind() { return MessageKind_V001.MESSAGE; }

  @Override
  public LifelineModel_V001 from() { return lifeline.lifeline; }

  @Override
  public double y() { return pressedAt.getY(); }

  @Override
  public LifelineModel_V001 target() { return isOnBar ? lifeline.lifeline : null; }

  @Override
  public void to(Point2D point, SequenceDiagramLayout layout) {
    isOnBar = bar.contains(point);
  }

  @Override
  public Line2D line() { return null; }

  @Override
  public List<Rectangle2D> frames() {
    return isOnBar ? List.of(bar.bar) : List.of();
  }

  @Override
  public List<Rectangle2D> ghostBars() {
    return isOnBar ? List.of(ActivationArea.newBarFrameOfSelfMessage(lifeline.centerX(), y(), bar.level + 1)) : List.of();
  }
}
