package classman.app;

import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;

/** What the user can do with the tree of the model: create packages and classes below the selected node, and delete it. */
class ModelTreeActions {
  private final JTree tree;
  private final ModelTreeModel treeModel;
  private final ClassmanModel_LIMO model;

  ModelTreeActions(JTree tree, ModelTreeModel treeModel, ClassmanModel_LIMO model) {
    this.tree = tree;
    this.treeModel = treeModel;
    this.model = model;
  }

  void createPackage() {
    Package_LIMO created = model.createPackage(targetPackage(), AppTexts.NEW_PACKAGE_NAME);
    startRenaming(created);
  }

  void createClassifier(ClassKind_V001 kind) {
    String name = AppTexts.newClassifierName(kind);
    startRenaming(model.createClassifier(targetPackage(), kind, name));
  }

  boolean canDelete() {
    AbstractNode_LIMO selected = selectedNode();
    return selected != null && selected != model.root() && !model.isReferenced(selected);
  }

  void deleteSelected() {
    if (!canDelete()) {
      return;
    }
    AbstractNode_LIMO selected = selectedNode();
    Package_LIMO parent = selected.parent();
    model.remove(selected);
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(parent).getPath()));
  }

  /** The package which gets the new element: the selected one, or the one which the selected class lies in. */
  private Package_LIMO targetPackage() {
    AbstractNode_LIMO selected = selectedNode();
    if (selected == null) {
      return model.root();
    }
    return selected instanceof Package_LIMO selectedPackage ? selectedPackage : selected.parent();
  }

  private AbstractNode_LIMO selectedNode() {
    TreePath path = tree.getSelectionPath();
    if (path == null) {
      return null;
    }
    return (AbstractNode_LIMO) ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }

  private void startRenaming(AbstractNode_LIMO created) {
    TreePath path = new TreePath(treeModel.treeNodeOf(created).getPath());
    tree.expandPath(path.getParentPath());
    tree.setSelectionPath(path);
    tree.startEditingAtPath(path);
  }
}
