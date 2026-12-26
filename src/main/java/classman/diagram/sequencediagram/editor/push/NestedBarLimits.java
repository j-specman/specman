package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.MessageArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

/** The room which a bar has to move up when a self message started it at another bar of its lifeline (rule 9 of the editor
 * specification): it stays a distance below the message which started the outer bar. Down it has no limit, the outer bar
 * grows with it. A bar which no self message started has no limit. */
final class NestedBarLimits {
  private final ActivationArea outer;
  private final MessageArea departure;
  private final MessageArea outerStart;

  private NestedBarLimits(ActivationArea outer, MessageArea departure, MessageArea outerStart) {
    this.outer = outer;
    this.departure = departure;
    this.outerStart = outerStart;
  }

  /** @throws IllegalArgumentException if the activation isn't one of the layout */
  static NestedBarLimits of(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, ActivationModel_V001 bar) {
    ActivationArea inner = layout.areaOf(bar);
    if (inner == null) {
      throw new IllegalArgumentException("The diagram has no such activation");
    }
    for (MessageModel_V001 message : model.messages()) {
      boolean isSelfStart = message.id != null && message.id.equals(bar.fromId) && message.isSelf();
      ActivationArea outer = isSelfStart ? layout.activationOf(message, true) : null;
      if (outer != null && outer != inner) {
        return new NestedBarLimits(outer, layout.areaOf(message), startOf(model, layout, outer));
      }
    }
    return new NestedBarLimits(null, null, null);
  }

  private static MessageArea startOf(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout,
                                     ActivationArea bar) {
    for (MessageModel_V001 message : model.messages()) {
      if (message.id != null && message.id.equals(bar.activation.fromId)) {
        return layout.areaOf(message);
      }
    }
    return null;
  }

  /** @return how far the bar can move up, unlimited if it is no nested bar */
  double up() {
    if (outer == null) {
      return Double.POSITIVE_INFINITY;
    }
    double outerTop = outerStart != null ? outerStart.arrivalY : outer.bar.getY();
    return Math.max(0, departure.arrowY - outerTop - ActivationArea.NESTED_START_GAP);
  }
}
