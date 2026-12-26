package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.CenterEndMenuItem;
import classman.diagram.common.editor.EditorTexts;
import classman.model.v001.shared.RelationEnd_V001;

import javax.swing.JPopupMenu;

/** The menu of the handle at an end of the selected anchor line: it links the end to the center of its note, or for the
 * end on the target to the point which the layout works out, again. The entry can't be chosen if the end is linked
 * already, and its tooltip says so. */
class AnchorLineEndContextMenu extends JPopupMenu {

  /** @param showDiagram shows the diagram as the editing has it now */
  AnchorLineEndContextMenu(SequenceDiagramEditing editing, RelationEnd_V001 end, EditorTexts texts,
                           Runnable showDiagram) {
    add(new CenterEndMenuItem(texts, editing.canCenterEnd(end), () -> {
      editing.centerEnd(end);
      showDiagram.run();
    }));
  }
}
