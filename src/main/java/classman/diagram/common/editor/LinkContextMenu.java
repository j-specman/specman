package classman.diagram.common.editor;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Font;

/** The menu of a selected link: opening what it leads to, which a double click does too, and showing that where the
 * host keeps it, and changing the name under its icon. */
public class LinkContextMenu extends JPopupMenu {

  /** @param rename starts to type the name of the selected link */
  public LinkContextMenu(LinkMenuActions editing, EditorTexts texts, Runnable rename) {
    JMenuItem open = new JMenuItem(texts.get("menu.link.open"));
    open.setFont(open.getFont().deriveFont(Font.BOLD));
    open.setEnabled(editing.canOpenSelectedLink());
    open.addActionListener(e -> editing.openSelectedLink());
    add(open);
    JMenuItem renameItem = new JMenuItem(texts.get("menu.link.rename"));
    renameItem.setEnabled(editing.canRenameSelectedLink());
    renameItem.addActionListener(e -> rename.run());
    add(renameItem);
    if (editing.canShowSelectedLinkTargetInModel()) {
      JMenuItem show = new JMenuItem(texts.get("menu.link.show.target.in.model"));
      show.addActionListener(e -> editing.showSelectedLinkTargetInModel());
      add(show);
    }
  }
}
