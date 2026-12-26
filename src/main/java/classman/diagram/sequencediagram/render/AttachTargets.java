package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AttachTarget;
import classman.diagram.common.render.BoxAttachTarget;

import java.util.List;

/** Finds what an anchor line can lead to: a lifeline, a message, an activation or a fragment. */
final class AttachTargets {

  private AttachTargets() {}

  /** @return the target with the ID, null if no lifeline, message, activation or fragment has it */
  static AttachTarget find(String id, List<LifelineArea> lifelines, List<MessageArea> messages,
                           List<ActivationArea> activations, List<FragmentArea> fragments) {
    for (LifelineArea lifeline : lifelines) {
      if (id.equals(lifeline.lifeline.id)) {
        return new LifelineAttachTarget(lifeline);
      }
    }
    for (MessageArea message : messages) {
      if (id.equals(message.message.id)) {
        return new MessageAttachTarget(message);
      }
    }
    for (ActivationArea activation : activations) {
      if (id.equals(activation.activation.id)) {
        return new ActivationAttachTarget(activation.bar);
      }
    }
    for (FragmentArea fragment : fragments) {
      if (id.equals(fragment.fragment.id)) {
        return new BoxAttachTarget(fragment.box);
      }
    }
    return null;
  }
}
