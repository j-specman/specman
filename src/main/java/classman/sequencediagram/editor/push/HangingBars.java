package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.MessageArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

import java.util.HashSet;
import java.util.Set;

/** How far a group of messages can move without leaving the bars which they hang at, or running into the bars next to
 * them (rule 6 of the editor specification): the bars which move with the group don't count, they are moved along. Down
 * a message stops a gap above the bottom of a bar it hangs at; up it stops a gap below the bottom of a bar of the same
 * lifeline above it, such as the nested bar of a self message above an arrow which leaves the outer bar. Ends with no bar,
 * the dot of a lost or found message and the end of a create or a delete, don't count. */
final class HangingBars {
  private HangingBars() {
  }

  /** @return how far the group can move down, unlimited if it hangs at no bar which stays */
  static double down(SequenceDiagramLayout layout, Set<MessageModel_V001> group) {
    Set<String> movingIds = idsOf(group);
    double limit = Double.POSITIVE_INFINITY;
    for (MessageModel_V001 message : group) {
      MessageArea area = layout.areaOf(message);
      for (boolean atStart : new boolean[] {true, false}) {
        ActivationArea bar = barOfEnd(layout, message, atStart);
        if (bar != null && !movingIds.contains(bar.activation.fromId)) {
          limit = Math.min(limit, bar.bar.getMaxY() - ActivationArea.NESTING_GAP - area.yOf(atStart));
        }
      }
    }
    return Math.max(0, limit);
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

  private static ActivationArea barOfEnd(SequenceDiagramLayout layout, MessageModel_V001 message, boolean atStart) {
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
