package classman.app;

import classman.app.tree.TreeIcons;
import classman.model.v001.shared.ClassKind_V001;

import javax.swing.Icon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Container;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;

/** The context menu of the model tree. New elements, diagrams and packages can only be made in a package, so the entries
 * are disabled for anything else. A right click selects the node under the mouse first, so the menu works on it. */
class ModelTreePopupMenu extends JPopupMenu {
  private final JTree tree;
  private final ModelTreeActions actions;
  private final ShowInDiagramMenu showInDiagramMenu;
  private final int showInDiagramIndex;
  private JMenuItem showInDiagramItem = new JMenuItem(AppTexts.SHOW_IN_DIAGRAM);
  private final JMenuItem renameItem = new JMenuItem(AppTexts.RENAME);
  private final JMenuItem newPackageItem;
  private final JMenu newElementMenu = new JMenu(AppTexts.NEW_ELEMENT);
  private final JMenu newDiagramMenu = new JMenu(AppTexts.NEW_DIAGRAM);
  private final JMenuItem deleteItem = new JMenuItem(AppTexts.DELETE);

  ModelTreePopupMenu(JTree tree, ModelTreeActions actions, ShowInDiagramMenu showInDiagramMenu) {
    this.tree = tree;
    this.actions = actions;
    this.showInDiagramMenu = showInDiagramMenu;
    newPackageItem = addItem(this, AppTexts.NEW_PACKAGE, TreeIcons.PACKAGE, actions::createPackage);
    add(newElementMenu);
    addItem(newElementMenu, AppTexts.CLASS, TreeIcons.CLASS, () -> actions.createClassifier(ClassKind_V001.CLASS));
    addItem(newElementMenu, AppTexts.INTERFACE, TreeIcons.INTERFACE, () -> actions.createClassifier(ClassKind_V001.INTERFACE));
    addItem(newElementMenu, AppTexts.ENUM, TreeIcons.ENUM, () -> actions.createClassifier(ClassKind_V001.ENUM));
    add(newDiagramMenu);
    addItem(newDiagramMenu, AppTexts.CLASS_DIAGRAM, TreeIcons.diagramOfKind(CLASS_KIND), actions::createClassDiagram);
    addItem(newDiagramMenu, AppTexts.SEQUENCE_DIAGRAM, TreeIcons.diagramOfKind(SEQUENCE_KIND), actions::createSequenceDiagram);
    addItem(newDiagramMenu, AppTexts.SKETCH_DIAGRAM, TreeIcons.diagramOfKind(SKETCH_KIND), actions::createSketchDiagram);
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
    showSelectionState();
    super.show(invoker, x, y);
  }

  /** Sets the entries by what is selected in the tree. */
  void showSelectionState() {
    remove(showInDiagramItem);
    showInDiagramItem = showInDiagramMenu.entryFor(actions.selectedElement());
    insert(showInDiagramItem, showInDiagramIndex);
    boolean canCreate = actions.canCreate();
    newPackageItem.setEnabled(canCreate);
    newElementMenu.setEnabled(canCreate);
    newDiagramMenu.setEnabled(canCreate);
    renameItem.setEnabled(actions.canRename());
    deleteItem.setEnabled(actions.canDelete());
  }

  private static JMenuItem addItem(Container menu, String text, Icon icon, Runnable work) {
    JMenuItem item = new JMenuItem(text, icon);
    item.addActionListener(e -> work.run());
    menu.add(item);
    return item;
  }
}
