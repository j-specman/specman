package classman.sequencediagram.editor.push;

import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.render.SequenceDiagramLayout;

/** A message which has moved down takes the activations along which it starts (rules 6 and 10): all the other messages
 * at such an activation move down by as much, and by that the activations they start. */
final class CarryInitiatedActivations implements PushRule {
  @Override
  public boolean apply(PushRun run, SequenceDiagramLayout layout, EventPlaces places) {
    boolean written = false;
    for (MessageModel_V001 message : run.model.messages()) {
      double distance = run.movedBy(message, places);
      if (distance <= PushRun.ROUNDING || message.id == null) {
        continue;
      }
      for (ActivationModel_V001 activation : run.model.activations()) {
        if (message.id.equals(activation.fromId)) {
          written |= carry(run, layout, places, activation, message, distance);
        }
      }
    }
    return written;
  }

  private boolean carry(PushRun run, SequenceDiagramLayout layout, EventPlaces places, ActivationModel_V001 activation,
                        MessageModel_V001 initiating, double distance) {
    boolean written = false;
    for (MessageModel_V001 other : layout.messagesAtBar(layout.areaOf(activation))) {
      if (other != initiating) {
        written |= run.raise(other, run.baseline.of(other) + distance, places);
      }
    }
    return written;
  }
}
