package classman.app;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.tree.TreePath;
import java.awt.Component;

/** The context menu of the profile tree. A right click selects the node under the mouse first, so the menu works on it. */
class ProfileTreePopupMenu extends JPopupMenu {
  private final JTree tree;
  private final ProfileTreeActions actions;
  private final JMenuItem propertiesItem = new JMenuItem(AppTexts.STEREOTYPE_PROPERTIES);
  private final JMenuItem renameItem = new JMenuItem(AppTexts.RENAME);
  private final JMenuItem deleteItem = new JMenuItem(AppTexts.DELETE);

  ProfileTreePopupMenu(JTree tree, ProfileTreeActions actions) {
    this.tree = tree;
    this.actions = actions;
    JMenuItem newItem = new JMenuItem(AppTexts.NEW_STEREOTYPE);
    newItem.addActionListener(e -> actions.createStereotype());
    add(newItem);
    addSeparator();
    propertiesItem.addActionListener(e -> actions.editSelected());
    add(propertiesItem);
    renameItem.addActionListener(e -> actions.renameSelected());
    add(renameItem);
    deleteItem.addActionListener(e -> actions.deleteSelected());
    add(deleteItem);
  }

  @Override
  public void show(Component invoker, int x, int y) {
    TreePath path = tree.getPathForLocation(x, y);
    if (path != null) {
      tree.setSelectionPath(path);
    }
    propertiesItem.setEnabled(actions.canEdit());
    renameItem.setEnabled(actions.canRename());
    deleteItem.setEnabled(actions.canDelete());
    super.show(invoker, x, y);
  }
}
