package classman.diagram.sequencediagram.editor;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;

/** A message which the user draws with a tool: what it is and where it starts and ends. */
interface NewMessageDrawing extends ConnectionDrawing {
  MessageKind_V001 kind();

  /** @return the lifeline the message starts at, null for a found message, which starts in a dot */
  LifelineModel_V001 from();

  /** @return the y where the mouse was pressed, where the arrow of the message will be */
  double y();

  /** @return the lifeline the message would end at, null if it ends in a dot or the drawing doesn't end at one */
  LifelineModel_V001 target();

  /** @return true if the message is made when the mouse is let go now, false if the drawing is dropped */
  default boolean isAccepted() {
    return target() != null;
  }

  /** @return the x of the dot of a lost or found message, null for a message which has none */
  default Integer openEndX() {
    return null;
  }
}
