package classman.app;

import classman.model.v001.shared.ClassKind_V001;

import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.tree.TreePath;
import java.awt.Component;

/** The context menu of the model tree. A right click selects the node under the mouse first, so the menu works on it. */
class ModelTreePopupMenu extends JPopupMenu {
  private final JTree tree;
  private final ModelTreeActions actions;
  private final ShowInDiagramMenu showInDiagramMenu;
  private final int showInDiagramIndex;
  private JMenuItem showInDiagramItem = new JMenuItem(AppTexts.SHOW_IN_DIAGRAM);
  private final JMenuItem renameItem = new JMenuItem(AppTexts.RENAME);
  private final JMenuItem deleteItem = new JMenuItem(AppTexts.DELETE);

  ModelTreePopupMenu(JTree tree, ModelTreeActions actions, ShowInDiagramMenu showInDiagramMenu) {
    this.tree = tree;
    this.actions = actions;
    this.showInDiagramMenu = showInDiagramMenu;
    addItem(AppTexts.NEW_PACKAGE, actions::createPackage);
    addItem(AppTexts.NEW_CLASS, () -> actions.createClassifier(ClassKind_V001.CLASS));
    addItem(AppTexts.NEW_INTERFACE, () -> actions.createClassifier(ClassKind_V001.INTERFACE));
    addItem(AppTexts.NEW_ENUM, () -> actions.createClassifier(ClassKind_V001.ENUM));
    addItem(AppTexts.NEW_CLASS_DIAGRAM, actions::createClassDiagram);
    addItem(AppTexts.NEW_SEQUENCE_DIAGRAM, actions::createSequenceDiagram);
    addItem(AppTexts.NEW_SKETCH_DIAGRAM, actions::createSketchDiagram);
    addSeparator();
    showInDiagramIndex = getComponentCount();
    add(showInDiagramItem);
    addSeparator();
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
    showInDiagramItem = showInDiagramMenu.entryFor(actions.selectedElement());
    insert(showInDiagramItem, showInDiagramIndex);
    renameItem.setEnabled(actions.canRename());
    deleteItem.setEnabled(actions.canDelete());
    super.show(invoker, x, y);
  }

  private void addItem(String text, Runnable work) {
    JMenuItem item = new JMenuItem(text);
    item.addActionListener(e -> work.run());
    add(item);
  }
}
