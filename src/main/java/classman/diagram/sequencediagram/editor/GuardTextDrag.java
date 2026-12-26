package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.GuardPlaceModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.render.OperandArea;

import java.awt.geom.Point2D;

/**
 * The dragging of the guard of an operand to another place in the box of the operand. The place is kept relative to the
 * box, as the percent of its width and height, so that it follows the box when that grows; the grip on the text stays
 * where it was pressed. The layout keeps the text inside of the box. Cancelling takes the place back.
 */
class GuardTextDrag implements DiagramGesture {
  private static final int PERCENT = 100;
  private final OperandModel_V001 operand;
  private final OperandArea area;
  private final double gripX;
  private final double gripY;
  private final GuardPlaceModel_V001 placeBefore;
  private boolean moved;

  /** @param area the operand as it is laid out before the drag, with a guard which is drawn */
  GuardTextDrag(OperandArea area, Point2D pressedAt) {
    this.operand = area.operand;
    this.area = area;
    this.gripX = pressedAt.getX() - area.guardArea.x;
    this.gripY = pressedAt.getY() - area.guardArea.y;
    this.placeBefore = area.operand.guardPlace;
  }

  @Override
  public boolean hasMoved() { return moved; }

  @Override
  public void to(Point2D at) {
    GuardPlaceModel_V001 place = new GuardPlaceModel_V001(percent(at.getX() - gripX - area.box.x, area.box.width),
      percent(at.getY() - gripY - area.box.y, area.box.height));
    if (!moved && isWhereItStands(place)) {
      return;
    }
    moved = true;
    operand.guardPlace = place;
  }

  private boolean isWhereItStands(GuardPlaceModel_V001 place) {
    return place.xPercent == percent(area.guardArea.x - area.box.x, area.box.width)
      && place.yPercent == percent(area.guardArea.y - area.box.y, area.box.height);
  }

  @Override
  public void cancel() {
    if (moved) {
      operand.guardPlace = placeBefore;
      moved = false;
    }
  }

  private static int percent(double distance, double whole) {
    return (int) Math.max(0, Math.min(PERCENT, Math.round(PERCENT * distance / whole)));
  }
}
