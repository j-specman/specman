package classman.diagram.classdiagram.editor;

import classman.diagram.common.editor.EditorTexts;

import javax.swing.JMenuItem;

/** The entry of a context menu which shows something of the diagram where the host keeps it, like in the explorer of a
 * model: the selected class, row or relation, or the diagram itself. */
final class ShowInModelMenuItem {
  private ShowInModelMenuItem() {
  }

  static JMenuItem of(EditorTexts texts, Runnable show) {
    JMenuItem item = new JMenuItem(texts.get("menu.show.in.model"));
    item.addActionListener(e -> show.run());
    return item;
  }
}
