package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;

import java.awt.Point;

/** What the buttons of the tool bar of the sequence diagram editor do. */
interface SequencePaletteListener {
  /** The button for lifelines was released at the point of the screen. */
  void lifelineDropped(LifelineKind_V001 kind, Point screenPoint);

  /** The button for notes was released at the point of the screen. */
  void noteDropped(Point screenPoint);

  /** The button for free boxes was released at the point of the screen. */
  void freeBoxDropped(Point screenPoint);

  /** The button for free texts was released at the point of the screen. */
  void freeTextDropped(Point screenPoint);

  /** The button for free boxes or free texts was clicked: it arms the tool, or puts it away if it is armed already. */
  void freeBoxToolToggled(FreeBoxTool tool);

  /** The mouse was pressed on a button which is dragged and not switched on, so that a tool which is armed is put away. */
  void dragSourcePressed();

  /** The button of a kind of message was pressed: it arms the tool, or puts it away if it is armed already. */
  void messageToolToggled(MessageKind_V001 kind);

  /** A kind of message was chosen in the menu of a button: it arms the tool. */
  void messageToolChosen(MessageKind_V001 kind);

  /** Like {@link #messageToolToggled} for a message which is made by a click or a drag of its own. */
  void specialToolToggled(SpecialMessageTool tool);

  /** Like {@link #messageToolChosen} for a message which is made by a click or a drag of its own. */
  void specialToolChosen(SpecialMessageTool tool);

  /** The button of a fragment was pressed: it arms the tool with the operator, or puts it away if it is armed with it. */
  void fragmentToolToggled(FragmentOperator_V001 operator);

  /** An operator was chosen in the menu of a button: it arms the tool. */
  void fragmentOperatorChosen(FragmentOperator_V001 operator);

  void anchorToolToggled();

  void formatPainterToggled();

  void zoomedIn();

  void zoomedOut();

  void copied();

  void exported();
}
