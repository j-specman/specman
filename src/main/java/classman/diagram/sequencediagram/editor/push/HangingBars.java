package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

import java.util.HashSet;
import java.util.Set;

/** How far a group of messages can move up without running into the bars next to them: it stops a gap below the bottom of
 * a bar of the same lifeline above it, such as the nested bar of a self message above an arrow which leaves the outer bar.
 * The bars which move with the group don't count, they are moved along. Ends with no bar, the dot of a lost or found
 * message and the end of a create or a delete, don't count. */
final class HangingBars {
  private HangingBars() {
  }

  /** @return how far the group can move up before an end of it comes too near to the bottom of a bar above it on the
   * same lifeline which stays, unlimited if there is none */
  static double up(SequenceDiagramLayout layout, Set<MessageModel_V001> group) {
    Set<String> movingIds = idsOf(group);
    double limit = Double.POSITIVE_INFINITY;
    for (MessageModel_V001 message : group) {
      MessageArea area = layout.areaOf(message);
      for (boolean atStart : new boolean[] {true, false}) {
        ActivationArea bar = barOfEnd(layout, message, atStart);
        if (bar == null || movingIds.contains(bar.activation.fromId)) {
          continue;
        }
        double y = area.yOf(atStart);
        for (ActivationArea above : layout.activationAreas) {
          boolean isAbove = above != bar && above.bar.getMaxY() <= y
            && above.activation.lifelineId.equals(bar.activation.lifelineId)
            && !movingIds.contains(above.activation.fromId);
          if (isAbove) {
            limit = Math.min(limit, y - above.bar.getMaxY() - ActivationArea.NESTING_GAP);
          }
        }
      }
    }
    return Math.max(0, limit);
  }

  static ActivationArea barOfEnd(SequenceDiagramLayout layout, MessageModel_V001 message, boolean atStart) {
    boolean hasBar = atStart || !message.kind.endsAtMiddleOfLifeline();
    return hasBar ? layout.activationOf(message, atStart) : null;
  }

  private static Set<String> idsOf(Set<MessageModel_V001> group) {
    Set<String> ids = new HashSet<>();
    for (MessageModel_V001 message : group) {
      ids.add(message.id);
    }
    return ids;
  }
}
