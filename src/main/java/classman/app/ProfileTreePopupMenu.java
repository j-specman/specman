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
  private final ShowInDiagramMenu showInDiagramMenu;
  private final int showInDiagramIndex;
  private JMenuItem showInDiagramItem = new JMenuItem(AppTexts.SHOW_IN_DIAGRAM);
  private final JMenuItem propertiesItem = new JMenuItem(AppTexts.STEREOTYPE_PROPERTIES);
  private final JMenuItem renameItem = new JMenuItem(AppTexts.RENAME);
  private final JMenuItem deleteItem = new JMenuItem(AppTexts.DELETE);
  private final JMenuItem copyItem = new JMenuItem(AppTexts.COPY);
  private final JMenuItem pasteItem = new JMenuItem(AppTexts.PASTE);

  ProfileTreePopupMenu(JTree tree, ProfileTreeActions actions, ShowInDiagramMenu showInDiagramMenu) {
    this.tree = tree;
    this.actions = actions;
    this.showInDiagramMenu = showInDiagramMenu;
    JMenuItem newItem = new JMenuItem(AppTexts.NEW_STEREOTYPE);
    newItem.addActionListener(e -> actions.createStereotype());
    add(newItem);
    JMenuItem newPackageItem = new JMenuItem(AppTexts.NEW_PACKAGE);
    newPackageItem.addActionListener(e -> actions.createProfilePackage());
    add(newPackageItem);
    addSeparator();
    copyItem.addActionListener(e -> actions.copySelected());
    add(copyItem);
    pasteItem.addActionListener(e -> actions.paste());
    add(pasteItem);
    addSeparator();
    showInDiagramIndex = getComponentCount();
    add(showInDiagramItem);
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
    remove(showInDiagramItem);
    showInDiagramItem = showInDiagramMenu.entryFor(actions.selectedStereotype());
    insert(showInDiagramItem, showInDiagramIndex);
    propertiesItem.setEnabled(actions.canEdit());
    renameItem.setEnabled(actions.canRename());
    deleteItem.setEnabled(actions.canDelete());
    copyItem.setEnabled(actions.canCopy());
    pasteItem.setEnabled(actions.canPaste());
    super.show(invoker, x, y);
  }
}
