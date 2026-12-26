package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.LifelineArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** Hanging a bar onto another lifeline: the bar, the bars of its lifeline which lie inside of it, and the ends of all the
 * messages at them go to the other lifeline, nothing else moves. A bar which a self message started is bound to the bar
 * of that message and stays. The other lifeline needs room: no bar of it near the span of the moving bars, and it has to
 * exist over the whole span. */
final class BarHanging {
  private static final double ROUNDING = 1;
  private final SequenceDiagramLayout layout;
  private final ActivationArea own;
  private final List<ActivationArea> moving = new ArrayList<>();
  private final List<MovingEnd> ends = new ArrayList<>();

  /** An end of a message which hangs at one of the moving bars. */
  private record MovingEnd(MessageModel_V001 message, boolean isAtStart) {
  }

  /** @throws IllegalArgumentException if the bar isn't one of the layout */
  BarHanging(SequenceDiagramLayout layout, ActivationModel_V001 bar) {
    this.layout = layout;
    this.own = layout.areaOf(bar);
    if (own == null) {
      throw new IllegalArgumentException("The diagram has no such activation");
    }
    moving.add(own);
    for (ActivationArea other : layout.activationAreas) {
      if (other.level > own.level && other.activation.lifelineId.equals(bar.lifelineId) && holds(own.bar, other.bar)) {
        moving.add(other);
      }
    }
    collectEnds();
  }

  private static boolean holds(Rectangle2D outer, Rectangle2D inner) {
    return inner.getY() >= outer.getY() - ROUNDING && inner.getMaxY() <= outer.getMaxY() + ROUNDING;
  }

  private void collectEnds() {
    String lifelineId = own.activation.lifelineId;
    for (ActivationArea bar : moving) {
      for (MessageModel_V001 message : layout.messagesAtBar(bar)) {
        for (boolean isAtStart : new boolean[] {true, false}) {
          String endId = isAtStart ? message.fromId : message.toId;
          if (lifelineId.equals(endId) && HangingBars.barOfEnd(layout, message, isAtStart) == bar) {
            ends.add(new MovingEnd(message, isAtStart));
          }
        }
      }
    }
  }

  /** @return true if a self message started the bar: it belongs to the bar of that message and can't leave it */
  boolean isBound() {
    return layout.outerBarOf(own) != null;
  }

  /** @return true if the bar can be hung onto the lifeline: it is another lifeline, the bar isn't bound, the lifeline
   * exists over the whole span of the moving bars and no bar of it is near that span */
  boolean fitsOn(String lifelineId) {
    LifelineArea target = layout.lifelineAreaWithId(lifelineId);
    if (target == null || lifelineId.equals(own.activation.lifelineId) || isBound()) {
      return false;
    }
    double top = own.bar.getY();
    double bottom = own.bar.getMaxY();
    if (target.head.getMaxY() > firstEndY() + ROUNDING || bottom > target.lineBottom + ROUNDING
        || makesSelfMessage(lifelineId)) {
      return false;
    }
    for (ActivationArea other : layout.activationAreas) {
      if (other.activation.lifelineId.equals(lifelineId) && !isClearOf(other, top, bottom)) {
        return false;
      }
    }
    return true;
  }

  /** @return true if a message would go from the lifeline to itself without both of its ends going along: the caller of
   * the bar, or a lifeline which the bar calls, which has no bar there */
  private boolean makesSelfMessage(String lifelineId) {
    for (MovingEnd end : ends) {
      MessageModel_V001 message = end.message();
      String otherId = end.isAtStart() ? message.toId : message.fromId;
      boolean isOtherMoving = ends.stream().anyMatch(other -> other.message() == message && other != end);
      if (lifelineId.equals(otherId) && !isOtherMoving) {
        return true;
      }
    }
    return false;
  }

  private static boolean isClearOf(ActivationArea other, double top, double bottom) {
    boolean isAbove = other.bar.getMaxY() + ActivationArea.NESTING_GAP <= top + ROUNDING;
    boolean isBelow = bottom + ActivationArea.NESTING_GAP <= other.bar.getY() + ROUNDING;
    return isAbove || isBelow;
  }

  private double firstEndY() {
    double first = own.bar.getY();
    for (MovingEnd end : ends) {
      first = Math.min(first, layout.areaOf(end.message()).yOf(end.isAtStart()));
    }
    return first;
  }

  /** Writes the new lifeline into the bars and the message ends; the dot of a lost or found message which the user
   * placed keeps its distance from the lifeline. */
  void hangOnto(String lifelineId, SequenceModelEdits edits) {
    LifelineArea from = layout.lifelineAreaWithId(own.activation.lifelineId);
    LifelineArea to = layout.lifelineAreaWithId(lifelineId);
    for (ActivationArea bar : moving) {
      edits.setActivationLifeline(bar.activation, lifelineId);
    }
    for (MovingEnd end : ends) {
      edits.setLifeline(end.message(), end.isAtStart(), lifelineId);
      MessageModel_V001 message = end.message();
      if (message.openEndX != null) {
        edits.setOpenEndX(message, (int) Math.round(message.openEndX + to.centerX() - from.centerX()));
      }
    }
  }
}
