package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** An activation which has a message at it that moved down below its bottom reaches down to it (rules 5 and 7), by a
 * longer extension, so that no message changes the order on its lifeline. */
final class CoverMessages implements PushRule {
  private static final double SAME_BOTTOM = 0.01;

  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (ActivationArea area : layout.activationAreas) {
      if (area.activation.toId == null) {
        continue;
      }
      double bottom = area.bar.getMaxY();
      double required = bottom;
      for (MessageModel_V001 message : layout.messagesAtBar(area)) {
        if (run.movedBy(message, places) > PushRun.ROUNDING) {
          required = Math.max(required, bottomNeededFor(area, message, layout));
        }
      }
      if (required > bottom + SAME_BOTTOM) {
        written |= run.extend(area.activation, required - bottom);
      }
    }
    return written;
  }

  private double bottomNeededFor(ActivationArea area, MessageModel_V001 message, SequenceDiagramLayout layout) {
    double needed = 0;
    for (boolean atStart : new boolean[] {true, false}) {
      if (layout.activationOf(message, atStart) == area) {
        double y = layout.areaOf(message).yOf(atStart);
        needed = Math.max(needed, ActivationArea.bottomEndingAt(area.bar.getY(), y));
      }
    }
    return needed;
  }
}
