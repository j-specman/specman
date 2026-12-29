package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.ShowInModelMenuItem;

import javax.swing.JPopupMenu;

/** The menu of the free area of the diagram, which is about the diagram as a whole. */
class DiagramContextMenu extends JPopupMenu {
  DiagramContextMenu(DiagramEditing editing, EditorTexts texts) {
    add(ShowInModelMenuItem.of(texts, editing::showDiagramInModel));
  }
}
