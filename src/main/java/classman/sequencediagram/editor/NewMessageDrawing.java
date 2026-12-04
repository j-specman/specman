package classman.sequencediagram.editor;

import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;

/** A message which the user draws with a tool: what it is and where it starts and ends. */
interface NewMessageDrawing extends ConnectionDrawing {
  MessageKind_V001 kind();

  LifelineModel_V001 from();

  /** @return the y where the mouse was pressed, where the arrow of the message will be */
  double y();

  /** @return the lifeline the message would end at, null if the drawing doesn't end at one and is dropped */
  LifelineModel_V001 target();
}
