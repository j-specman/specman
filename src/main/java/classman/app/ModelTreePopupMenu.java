package classman.app;

import classman.app.tree.TreeIcons;
import classman.model.live.Diagram_LIMO;
import classman.model.v001.shared.ClassKind_V001;

import javax.swing.Icon;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JTree;
import javax.swing.tree.TreePath;
import java.awt.Component;
import java.awt.Container;
import java.awt.Font;
import java.util.function.Consumer;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;

/** The context menu of the model tree. It only has the entries which make sense for what is selected: a diagram can be
 * opened, and new elements, diagrams and packages can only be made in a package, so the entries for them are not there
 * for anything else, not even disabled. A right click selects the node under the mouse first, so the menu works on it. */
class ModelTreePopupMenu extends JPopupMenu {
  private final JTree tree;
  private final ModelTreeActions actions;
  private final ShowInDiagramMenu showInDiagramMenu;
  private final JMenuItem openItem = new JMenuItem(AppTexts.OPEN_DIAGRAM);
  private JMenuItem showInDiagramItem = new JMenuItem(AppTexts.SHOW_IN_DIAGRAM);
  private final JMenuItem renameItem = new JMenuItem(AppTexts.RENAME);
  private final JMenuItem newPackageItem = new JMenuItem(AppTexts.NEW_PACKAGE, TreeIcons.PACKAGE);
  private final JMenu newElementMenu = new JMenu(AppTexts.NEW_ELEMENT);
  private final JMenu newDiagramMenu = new JMenu(AppTexts.NEW_DIAGRAM);
  private final JMenuItem deleteItem = new JMenuItem(AppTexts.DELETE);

  /** @param opening shows a diagram */
  ModelTreePopupMenu(JTree tree, ModelTreeActions actions, ShowInDiagramMenu showInDiagramMenu,
                     Consumer<Diagram_LIMO> opening) {
    this.tree = tree;
    this.actions = actions;
    this.showInDiagramMenu = showInDiagramMenu;
    openItem.setFont(openItem.getFont().deriveFont(Font.BOLD));
    openItem.addActionListener(e -> {
      if (actions.selectedElement() instanceof Diagram_LIMO diagram) {
        opening.accept(diagram);
      }
    });
    newPackageItem.addActionListener(e -> actions.createPackage());
    addItem(newElementMenu, AppTexts.CLASS, TreeIcons.CLASS, () -> actions.createClassifier(ClassKind_V001.CLASS));
    addItem(newElementMenu, AppTexts.INTERFACE, TreeIcons.INTERFACE, () -> actions.createClassifier(ClassKind_V001.INTERFACE));
    addItem(newElementMenu, AppTexts.ENUM, TreeIcons.ENUM, () -> actions.createClassifier(ClassKind_V001.ENUM));
    addItem(newDiagramMenu, AppTexts.CLASS_DIAGRAM, TreeIcons.diagramOfKind(CLASS_KIND), actions::createClassDiagram);
    addItem(newDiagramMenu, AppTexts.SEQUENCE_DIAGRAM, TreeIcons.diagramOfKind(SEQUENCE_KIND), actions::createSequenceDiagram);
    addItem(newDiagramMenu, AppTexts.SKETCH_DIAGRAM, TreeIcons.diagramOfKind(SKETCH_KIND), actions::createSketchDiagram);
    renameItem.addActionListener(e -> actions.renameSelected());
    deleteItem.addActionListener(e -> actions.deleteSelected());
    showSelectionState();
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

  /** Puts together the entries which are there for what is selected in the tree. */
  void showSelectionState() {
    removeAll();
    Object selected = actions.selectedElement();
    if (selected instanceof Diagram_LIMO) {
      add(openItem);
      addSeparator();
    }
    if (actions.canCreate()) {
      add(newPackageItem);
      add(newElementMenu);
      add(newDiagramMenu);
      addSeparator();
    }
    showInDiagramItem = showInDiagramMenu.entryFor(selected);
    add(showInDiagramItem);
    addSeparator();
    renameItem.setEnabled(actions.canRename());
    add(renameItem);
    deleteItem.setEnabled(actions.canDelete());
    add(deleteItem);
  }

  private static JMenuItem addItem(Container menu, String text, Icon icon, Runnable work) {
    JMenuItem item = new JMenuItem(text, icon);
    item.addActionListener(e -> work.run());
    menu.add(item);
    return item;
  }
}
