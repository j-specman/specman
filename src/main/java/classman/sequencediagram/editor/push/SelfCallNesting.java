package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.render.ActivationArea;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** The bar which a synchronous self message starts lies inside of the bar which the message leaves, with a gap below it
 * (rule 9 of the editor specification). The loop comes back a little below the departure and the nested bar has a height
 * of its own, so a self message near the end of a bar needs room: the bar reaches further down, by the end message which
 * moves along with the followers, or else by an extension. */
final class SelfCallNesting {
  private SelfCallNesting() {
  }

  /** @return the bar which the departure of the self message leaves, if the bar is the one which that message starts;
   * null for any other bar */
  static ActivationArea outerOf(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout, ActivationArea nested) {
    for (MessageModel_V001 message : model.messages()) {
      boolean isStarter = message.id != null && message.id.equals(nested.activation.fromId);
      if (isStarter && message.isSelf() && message.kind == MessageKind_V001.MESSAGE) {
        ActivationArea outer = layout.activationOf(message, true);
        return outer == nested ? null : outer;
      }
    }
    return null;
  }

  /** @return the y the bottom of the bar which holds the nested bar must reach */
  static double requiredBottom(ActivationArea nested) {
    return nested.bar.getMaxY() + ActivationArea.NESTING_GAP;
  }
}
