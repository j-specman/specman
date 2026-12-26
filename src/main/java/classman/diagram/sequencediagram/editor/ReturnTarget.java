package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.render.ActivationArea;
import classman.diagram.sequencediagram.render.SequenceDiagramLayout;

/** The one rule for returns which the editor keeps, and only when a return is made: it starts at a bar, and it ends at the
 * bar which the message that starts that bar left. Afterwards a return is a message like any other, the user moves and
 * reconnects it as he pleases. */
final class ReturnTarget {
  private final SequenceDiagramModel_V001 model;
  private final SequenceDiagramLayout layout;

  ReturnTarget(SequenceDiagramModel_V001 model, SequenceDiagramLayout layout) {
    this.model = model;
    this.layout = layout;
  }

  /** @param lifelineId the lifeline the return leaves, null if it leaves none
   * @param y the y of the arrow
   * @return the bar the return ends at: the one which the message left which starts the bar of the lifeline at the y.
   * Null if the lifeline has no bar there, or that message left none, like a found message: then no return can be made. */
  ActivationArea barFor(String lifelineId, double y) {
    ActivationArea source = lifelineId == null ? null : layout.barAt(lifelineId, y);
    if (source == null || source.activation.fromId == null) {
      return null;
    }
    for (MessageModel_V001 message : model.messages()) {
      if (source.activation.fromId.equals(message.id)) {
        return layout.activationOf(message, true);
      }
    }
    return null;
  }
}
