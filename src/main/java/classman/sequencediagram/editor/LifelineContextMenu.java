package classman.sequencediagram.editor;

import classman.common.editor.Can;
import classman.common.editor.EditorTexts;
import classman.sequencediagram.model.v001.LifelineModel_V001;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

/** The menu of a lifeline: the submenu for its stereotype, and adding a tagged value, which is typed into its place in
 * the head right away. An entry which doesn't fit the lifeline right now is there but can't be chosen, and its tooltip
 * says why. */
class LifelineContextMenu extends JPopupMenu {

  /** @param showDiagram shows the diagram as the editing has it now */
  LifelineContextMenu(SequenceDiagramEditing editing, LifelineModel_V001 lifeline, SequenceTextEditor textEditor,
                      EditorTexts texts, Runnable showDiagram) {
    add(new LifelineStereotypeMenu(editing, lifeline, textEditor, texts, showDiagram));
    add(entry(texts.get("menu.class.add.taggedvalue"), editing.canAddTaggedValueTo(lifeline),
      () -> textEditor.startNewTaggedValue(lifeline)));
  }

  private static JMenuItem entry(String label, Can can, Runnable action) {
    JMenuItem item = new JMenuItem(label);
    can.applyTo(item);
    item.addActionListener(e -> action.run());
    return item;
  }
}
