package classman.sequencediagram.editor;

import classman.common.editor.EditorTexts;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import javax.swing.JPopupMenu;

/** The menu of a lifeline: the submenu for its stereotype. An entry which doesn't fit the lifeline right now is there
 * but can't be chosen, and its tooltip says why. */
class LifelineContextMenu extends JPopupMenu {

  /** @param showDiagram shows the diagram as the editing has it now */
  LifelineContextMenu(SequenceDiagramEditing editing, LifelineModel_V001 lifeline, SequenceTextEditor textEditor,
                      EditorTexts texts, Runnable showDiagram) {
    add(new LifelineStereotypeMenu(editing, lifeline, textEditor, texts, showDiagram));
  }
}
