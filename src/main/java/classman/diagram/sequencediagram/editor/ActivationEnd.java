package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

/** A message which an activation may end at, and where the bottom of its bar would be then, without an extension. */
final class ActivationEnd {
  final MessageModel_V001 message;
  final double bottom;

  ActivationEnd(MessageModel_V001 message, double bottom) {
    this.message = message;
    this.bottom = bottom;
  }
}
