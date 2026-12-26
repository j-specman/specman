package classman.diagram.sequencediagram.render;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Finds what a finished layout draws which the diagram can't mean: an arrow end which belongs to a bar but hangs in the
 * air above or below it, and a bar which a self message starts and which reaches out of the bar it lies in. The layout
 * draws both as they are, so only a check of the layout sees them. The editor never makes one, a file written by hand or
 * by an agent can. */
public final class LayoutProblems {
  private static final double TOLERANCE = 1;

  private LayoutProblems() {
  }

  /** @return a description of each problem, empty if there is none */
  public static List<String> of(SequenceDiagramLayout layout) {
    List<String> problems = new ArrayList<>();
    for (MessageArea area : layout.messageAreas) {
      for (boolean atStart : new boolean[] {true, false}) {
        ActivationArea bar = layout.activationOf(area.message, atStart);
        double y = area.yOf(atStart);
        if (bar != null && (y < bar.bar.getY() - TOLERANCE || y > bar.bar.getMaxY() + TOLERANCE)) {
          problems.add(describeHangingEnd(area.message, atStart, bar, y));
        }
      }
    }
    for (ActivationArea nested : layout.activationAreas) {
      ActivationArea outer = layout.outerBarOf(nested);
      if (outer != null && nested.bar.getMaxY() > outer.bar.getMaxY() + TOLERANCE) {
        problems.add(describeProtrudingBar(nested, outer));
      }
    }
    return problems;
  }

  private static String describeHangingEnd(MessageModel_V001 message, boolean atStart, ActivationArea bar, double y) {
    boolean isBelow = y > bar.bar.getMaxY();
    String id = message.id == null ? "" : " " + message.id;
    String remedy = isBelow
      ? "lengthen the activation with extend=" + (int) Math.ceil(y - bar.bar.getMaxY() + bar.activation.extension)
      : "give the message another activation";
    return "The " + message.kind.keyword + id + " would hang in the air at its " + (atStart ? "start" : "end")
      + ": it belongs to the activation " + bar.activation.id + ", which " + (isBelow ? "ends above" : "starts below")
      + " it. Put the message between the messages of the activation or " + remedy;
  }

  private static String describeProtrudingBar(ActivationArea nested, ActivationArea outer) {
    int needed = (int) Math.ceil(nested.bar.getMaxY() + ActivationArea.NESTING_GAP - outer.bar.getMaxY()
      + outer.activation.extension);
    return "The activation " + nested.activation.id + " which the self message " + nested.activation.fromId
      + " starts reaches out of the activation " + outer.activation.id + " which the message leaves. Put the self message"
      + " before the message which ends the outer activation or lengthen it with extend=" + needed;
  }
}
