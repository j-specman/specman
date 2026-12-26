package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Point2D;
import java.util.List;
import java.util.Objects;
import java.util.function.Consumer;

/** The dragging of the bottom of a bar, which puts it where the mouse is, within what {@link ActivationReach} allows.
 * The bar ends at the message which {@link ActivationEndChoices} gives and whose bar reaches the least bit above the
 * wanted bottom, and is extended by what is left down to it. So the bar follows the mouse without a snap, and the same
 * mouse position always gives the same bar. A message which has no ID gets one while the activation ends at it, and
 * loses it again when the bar moves on. */
class ActivationResize implements DiagramGesture {
  private final ActivationModel_V001 activation;
  private final List<ActivationEnd> choices;
  private final ActivationReach reach;
  private final double grabOffset;
  private final Consumer<MessageModel_V001> giveId;
  private final String endBefore;
  private final int extensionBefore;
  private MessageModel_V001 messageGivenId;

  /** @param choices where the bar may end, in the order of the time
   * @param grabOffset the distance from where the mouse was pressed down to the bottom of the bar, so that the bar
   * doesn't jump when the mouse starts to move
   * @param giveId gives a message an ID, if it has none */
  ActivationResize(ActivationModel_V001 activation, List<ActivationEnd> choices, ActivationReach reach,
                   double grabOffset, Consumer<MessageModel_V001> giveId) {
    this.activation = activation;
    this.choices = choices;
    this.reach = reach;
    this.grabOffset = grabOffset;
    this.giveId = giveId;
    this.endBefore = activation.toId;
    this.extensionBefore = activation.extension;
  }

  @Override
  public boolean hasMoved() {
    return !Objects.equals(activation.toId, endBefore) || activation.extension != extensionBefore;
  }

  /** Puts the bottom of the bar where the mouse is, or as near to it as the bar is allowed to go. */
  @Override
  public void to(Point2D at) {
    if (choices.isEmpty()) {
      return;
    }
    double bottom = reach.allowedNear(at.getY() + grabOffset);
    ActivationEnd end = choices.get(0);
    for (ActivationEnd choice : choices) {
      if (choice.bottom <= bottom) {
        end = choice;
      }
    }
    endAt(end.message);
    activation.extension = (int) Math.ceil(Math.max(0, bottom - end.bottom));
  }

  private void endAt(MessageModel_V001 message) {
    if (message.id != null && message.id.equals(activation.toId)) {
      return;
    }
    takeBackGivenId();
    if (message.id == null) {
      giveId.accept(message);
      messageGivenId = message;
    }
    activation.toId = message.id;
  }

  private void takeBackGivenId() {
    if (messageGivenId != null) {
      messageGivenId.id = null;
      messageGivenId = null;
    }
  }

  /** Lets the activation end where it did before the first move. */
  @Override
  public void cancel() {
    takeBackGivenId();
    activation.toId = endBefore;
    activation.extension = extensionBefore;
  }
}
