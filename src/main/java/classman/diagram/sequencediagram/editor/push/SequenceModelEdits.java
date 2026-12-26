package classman.diagram.sequencediagram.editor.push;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** The writes which the push solver makes to a model, kept so that a gesture can take them back. */
public final class SequenceModelEdits {
  private final List<Runnable> restorers = new ArrayList<>();
  private boolean isForbidden;
  private boolean isJumped;
  private boolean isHeldAtContact;

  /** Notes that the push has put something in a place where it can't be left, which the user is told. */
  public void markForbidden() {
    isForbidden = true;
  }

  /** Notes that the push has put a group in front of what stopped it, because there was room at the mouse. */
  public void markJumped() {
    isJumped = true;
  }

  /** @return true if the push is a jump over an obstacle */
  public boolean isJumped() {
    return isJumped;
  }

  /** Notes that the mouse is beyond what stops the push, which holds the group at the contact since it has no room to jump. */
  public void markHeldAtContact() {
    isHeldAtContact = true;
  }

  /** @return true if the push is held at an obstacle which the mouse is beyond */
  public boolean isHeldAtContact() {
    return isHeldAtContact;
  }

  /** @return true if the push would put something in a place where it can't be dropped: the header row of an operand */
  public boolean isForbidden() {
    return isForbidden;
  }

  public void setOperandHeight(OperandModel_V001 operand, Integer height) {
    Integer before = operand.height;
    restorers.add(() -> operand.height = before);
    operand.height = height;
  }

  public void setY(EventModel_V001 event, Integer y) {
    Integer before = event.y;
    restorers.add(() -> event.y = before);
    event.y = y;
  }

  void setExtension(ActivationModel_V001 activation, int extension) {
    int before = activation.extension;
    restorers.add(() -> activation.extension = before);
    activation.extension = extension;
  }

  void setActivationName(MessageModel_V001 message, boolean atStart, String activationId) {
    String before = atStart ? message.fromActivationId : message.toActivationId;
    restorers.add(() -> writeActivationName(message, atStart, before));
    writeActivationName(message, atStart, activationId);
  }

  private static void writeActivationName(MessageModel_V001 message, boolean atStart, String activationId) {
    if (atStart) {
      message.fromActivationId = activationId;
    }
    else {
      message.toActivationId = activationId;
    }
  }

  void setLifeline(MessageModel_V001 message, boolean atStart, String lifelineId) {
    String before = atStart ? message.fromId : message.toId;
    restorers.add(() -> writeLifeline(message, atStart, before));
    writeLifeline(message, atStart, lifelineId);
  }

  private static void writeLifeline(MessageModel_V001 message, boolean atStart, String lifelineId) {
    if (atStart) {
      message.fromId = lifelineId;
    }
    else {
      message.toId = lifelineId;
    }
  }

  void setActivationLifeline(ActivationModel_V001 activation, String lifelineId) {
    String before = activation.lifelineId;
    restorers.add(() -> activation.lifelineId = before);
    activation.lifelineId = lifelineId;
  }

  void setOpenEndX(MessageModel_V001 message, Integer x) {
    Integer before = message.openEndX;
    restorers.add(() -> message.openEndX = before);
    message.openEndX = x;
  }

  void setEnd(ActivationModel_V001 activation, String endMessageId, int extension) {
    String endBefore = activation.toId;
    int extensionBefore = activation.extension;
    restorers.add(() -> {
      activation.toId = endBefore;
      activation.extension = extensionBefore;
    });
    activation.toId = endMessageId;
    activation.extension = extension;
  }

  <T> void swap(List<T> list, int first, int second) {
    Collections.swap(list, first, second);
    restorers.add(() -> Collections.swap(list, first, second));
  }

  public <T> void add(List<T> list, int index, T element) {
    list.add(index, element);
    restorers.add(() -> list.remove(index));
  }

  public <T> void remove(List<T> list, T element) {
    int index = indexOfSame(list, element);
    list.remove(index);
    restorers.add(() -> list.add(index, element));
  }

  private static <T> int indexOfSame(List<T> list, T element) {
    for (int i = 0; i < list.size(); i++) {
      if (list.get(i) == element) {
        return i;
      }
    }
    throw new IllegalArgumentException("The list doesn't hold the element");
  }

  /** Takes over the writes of a later step, so that reverting this reverts them first. */
  public void append(SequenceModelEdits later) {
    restorers.addAll(later.restorers);
    later.restorers.clear();
    isForbidden |= later.isForbidden;
    isJumped |= later.isJumped;
    isHeldAtContact |= later.isHeldAtContact;
  }

  /** @return true if nothing was written */
  public boolean isEmpty() {
    return restorers.isEmpty();
  }

  /** Puts everything back as it was before the first write. */
  public void revert() {
    for (int i = restorers.size() - 1; i >= 0; i--) {
      restorers.get(i).run();
    }
    restorers.clear();
    isForbidden = false;
    isJumped = false;
    isHeldAtContact = false;
  }
}
