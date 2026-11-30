package classman.sequencediagram.render;

import classman.common.render.AttachTarget;

import java.util.List;

/** Finds what an anchor line can lead to: a lifeline or a message. */
final class AttachTargets {

  private AttachTargets() {}

  /** @return the target with the ID, null if no lifeline or message has it */
  static AttachTarget find(String id, List<LifelineArea> lifelines, List<MessageArea> messages) {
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
    return null;
  }
}
