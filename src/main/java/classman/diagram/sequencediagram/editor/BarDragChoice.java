package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The dragging of the body of a selected bar, which moves it up and down or hangs it onto another lifeline: the
 * direction in which the mouse first leaves the point where it went down decides, and stays until the mouse is let go. */
class BarDragChoice implements DiagramGesture {
  /** How far the mouse has to leave the point where it went down before the direction is taken. */
  static final double SLOP = 3;
  private final Point2D pressed;
  private final DiagramGesture upAndDown;
  private final DiagramGesture sideways;
  private DiagramGesture chosen;

  BarDragChoice(Point2D pressed, DiagramGesture upAndDown, DiagramGesture sideways) {
    this.pressed = pressed;
    this.upAndDown = upAndDown;
    this.sideways = sideways;
  }

  @Override
  public void to(Point2D at) {
    if (chosen == null) {
      double dx = Math.abs(at.getX() - pressed.getX());
      double dy = Math.abs(at.getY() - pressed.getY());
      if (Math.max(dx, dy) < SLOP) {
        return;
      }
      chosen = dx > dy ? sideways : upAndDown;
    }
    chosen.to(at);
  }

  @Override
  public boolean hasMoved() {
    return chosen != null && chosen.hasMoved();
  }

  @Override
  public void cancel() {
    if (chosen != null) {
      chosen.cancel();
    }
  }

  @Override
  public void finish() {
    if (chosen != null) {
      chosen.finish();
    }
  }

  @Override
  public boolean isAcceptable(SequenceDiagramLayout layout) {
    return chosen == null || chosen.isAcceptable(layout);
  }

  @Override
  public boolean isDropForbidden(SequenceDiagramLayout layout) {
    return chosen != null && chosen.isDropForbidden(layout);
  }

  @Override
  public Rectangle2D connectionTarget() {
    return chosen == null ? null : chosen.connectionTarget();
  }

  @Override
  public SelectionMarks marks() {
    return chosen == null ? null : chosen.marks();
  }
}
