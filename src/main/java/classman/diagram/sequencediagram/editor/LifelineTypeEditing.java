package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.HostClass;
import classman.diagram.common.editor.PendingBlankText;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.change.LifelineTypeChanger_V001;

/** Types, changes and removes the type of a lifeline. A lifeline which shows no type gets a blank row for the typing,
 * which is part of the picture, not of the diagram: it is taken away again before anything is written, and when it is
 * dropped. The type which a lifeline has already is edited where it stands. */
class LifelineTypeEditing {
  /** The one blank which stands for the blank row, a type which is empty would show no row. */
  private static final String BLANK = " ";

  private final PendingBlankText pending = new PendingBlankText(BLANK);
  private final LifelineTypeChanger_V001 changer = new LifelineTypeChanger_V001();
  private LifelineModel_V001 pendingOwner;

  /** @return the text of the type as the user edits it, empty if the lifeline shows none, which is also what the
   * blank row stands for, and a type which a change set has removed */
  String textOf(LifelineModel_V001 lifeline) {
    return lifeline == pendingOwner || lifeline.type == null ? "" : lifeline.type;
  }

  /** Puts the blank row into the head of the lifeline if it shows no type.
   * @return true if it has, which the layout has to show */
  boolean putBlankRowIfMissing(LifelineModel_V001 lifeline) {
    if (!textOf(lifeline).isEmpty()) {
      return false;
    }
    pending.replace(lifeline.type, text -> lifeline.type = text);
    pendingOwner = lifeline;
    return true;
  }

  /** Gives the lifeline the type, the empty text takes it away.
   * @param changeSet the change set which tracks the changes, null if changes are not tracked
   * @return true if the diagram has changed, false if the type is the same */
  boolean set(LifelineModel_V001 lifeline, String newText, String changeSet) {
    discardPending();
    if (textOf(lifeline).equals(newText)) {
      return false;
    }
    if (changeSet == null) {
      changer.setType(lifeline, newText);
    }
    else {
      changer.setType(lifeline, newText, changeSet);
    }
    return true;
  }

  /** Gives the lifeline the class as its type: the name of the class, with the reference to it. While changes are
   * tracked the type is only the text, as the format marks no change of a reference.
   * @param changeSet the change set which tracks the changes, null if changes are not tracked
   * @return true if the diagram has changed, false if the lifeline has that class as type already */
  boolean setFromModel(LifelineModel_V001 lifeline, HostClass hostClass, String changeSet) {
    discardPending();
    if (changeSet != null) {
      return set(lifeline, hostClass.name(), changeSet);
    }
    if (textOf(lifeline).equals(hostClass.name()) && hostClass.id().equals(lifeline.typeId)) {
      return false;
    }
    changer.setTypeFromClass(lifeline, hostClass.name(), hostClass.id());
    return true;
  }

  /** Takes the blank row away again if it is still there, and gives the lifeline back the type it replaced.
   * @return true if there was one */
  boolean discardPending() {
    pendingOwner = null;
    return pending.discard();
  }
}
