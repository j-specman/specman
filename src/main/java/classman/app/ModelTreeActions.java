package classman.app;

import classman.app.tree.ModelTreeModel;
import classman.app.tree.PendingNode;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramSerializer_V001;
import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ClassKind_V001;

import javax.swing.JTree;
import javax.swing.SwingUtilities;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreeCellEditor;
import javax.swing.tree.TreePath;
import java.util.List;
import java.util.function.BiFunction;

/** What the user can do with the tree of the model: create packages and classes below the selected node, and delete it
 * or a relation. */
class ModelTreeActions {
  private final JTree tree;
  private final ModelTreeModel treeModel;
  private final ClassmanModel_LIMO model;
  private final DeletionConfirmer confirmer;

  ModelTreeActions(JTree tree, ModelTreeModel treeModel, ClassmanModel_LIMO model, DeletionConfirmer confirmer) {
    this.tree = tree;
    this.treeModel = treeModel;
    this.model = model;
    this.confirmer = confirmer;
  }

  void createPackage() {
    startCreating((parent, name) -> model.createPackage(parent, name));
  }

  void createClassifier(ClassKind_V001 kind) {
    startCreating((parent, name) -> model.createClassifier(parent, kind, name));
  }

  /** Makes an empty class diagram below the selected node. It is opened by a double click. */
  void createClassDiagram() {
    startCreating((parent, name) -> {
      String id = model.newId();
      ClassDiagramModel_V001 source = new ClassDiagramModel_V001(name);
      source.id = id;
      return model.createDiagram(parent, id, ClassDiagramKind.KEYWORD, name,
        new ClassDiagramSerializer_V001().serialize(source));
    });
  }

  /**
   * Lets the user type the name of a new element into its place in the tree, below the selected package or beside the
   * selected element. Only a name makes the element, in one step for undo. With no name, or if the user gives up, there
   * is no element and nothing to undo.
   * @param create makes the element in the package with the name, which is not empty
   */
  private void startCreating(BiFunction<Package_LIMO, String, AbstractNode_LIMO> create) {
    Package_LIMO parent = targetPackage();
    PendingNode pending = new PendingNode(parent, name -> select(create.apply(parent, name)));
    DefaultMutableTreeNode place = treeModel.addPending(pending);
    TreePath path = new TreePath(place.getPath());
    tree.expandPath(path.getParentPath());
    tree.setSelectionPath(path);
    SwingUtilities.invokeLater(() -> startTyping(place, path));
  }

  /** Shows the place and starts the editing in it. That waits until the tree has made room for the new row, otherwise the
   * place can be out of sight, which leaves the user with a field which can't be seen. */
  private void startTyping(DefaultMutableTreeNode place, TreePath path) {
    if (place.getParent() == null) {
      return;
    }
    tree.scrollPathToVisible(path);
    TreeCellEditor editor = tree.getCellEditor();
    editor.addCellEditorListener(new PendingCreationEnd(editor, treeModel));
    tree.startEditingAtPath(path);
  }

  private void select(AbstractNode_LIMO node) {
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(node).getPath()));
  }

  /** @return whether the selected element has a name which can be typed in the tree */
  boolean canRename() {
    return selectedElement() instanceof AbstractNode_LIMO;
  }

  /** Lets the user type another name for the selected package, class or diagram. */
  void renameSelected() {
    if (canRename()) {
      tree.startEditingAtPath(tree.getSelectionPath());
    }
  }

  boolean canDelete() {
    Object selected = selectedElement();
    return selected instanceof Relation_LIMO || selected instanceof AbstractNode_LIMO node && node != model.root();
  }

  /** Deletes the selected node or relation with what depends on it. If more than the element goes, the user is told
   * first and may give up. Afterwards the package or class where it was is selected. */
  void deleteSelected() {
    if (!canDelete()) {
      return;
    }
    AbstractElement_LIMO selected = (AbstractElement_LIMO) selectedElement();
    AbstractElement_LIMO where = selected instanceof Relation_LIMO relation ? relation.sourceClass() : selected.container();
    ModelDeletion deletion = new ModelDeletion(model, List.of(selected), null);
    DeletionWarning warning = deletion.warning();
    if (warning != null && !confirmer.confirm(warning)) {
      return;
    }
    deletion.perform();
    DefaultMutableTreeNode whereNode = where == null ? null : treeModel.treeNodeOf(where);
    if (whereNode != null) {
      tree.setSelectionPath(new TreePath(whereNode.getPath()));
    }
  }

  /** The package which gets the new element: the selected one, or the one which the selected class or the class of the
   * selected member lies in. */
  private Package_LIMO targetPackage() {
    Object selected = selectedElement();
    if (selected instanceof AbstractMember_LIMO member) {
      return member.classifier().parent();
    }
    if (selected instanceof Relation_LIMO relation && relation.sourceClass() != null) {
      return relation.sourceClass().parent();
    }
    if (selected instanceof Package_LIMO selectedPackage) {
      return selectedPackage;
    }
    return selected instanceof AbstractNode_LIMO node ? node.parent() : model.root();
  }

  private Object selectedElement() {
    TreePath path = tree.getSelectionPath();
    return path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }
}
