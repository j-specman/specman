package classman.app;

import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractMember_LIMO;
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
  private final DeletionConfirmer confirmer;

  ModelTreeActions(JTree tree, ModelTreeModel treeModel, ClassmanModel_LIMO model, DeletionConfirmer confirmer) {
    this.tree = tree;
    this.treeModel = treeModel;
    this.model = model;
    this.confirmer = confirmer;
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
    return selected != null && selected != model.root();
  }

  /** Deletes the selected node with what depends on it. If more than the node goes, the user is told first and may give
   * up. */
  void deleteSelected() {
    if (!canDelete()) {
      return;
    }
    AbstractNode_LIMO selected = selectedNode();
    Package_LIMO parent = selected.parent();
    ModelDeletion deletion = new ModelDeletion(model, selected);
    DeletionWarning warning = deletion.warning();
    if (warning != null && !confirmer.confirm(warning)) {
      return;
    }
    deletion.perform();
    tree.setSelectionPath(new TreePath(treeModel.treeNodeOf(parent).getPath()));
  }

  /** The package which gets the new element: the selected one, or the one which the selected class or the class of the
   * selected member lies in. */
  private Package_LIMO targetPackage() {
    Object selected = selectedElement();
    if (selected instanceof AbstractMember_LIMO member) {
      return member.classifier().parent();
    }
    if (selected instanceof Package_LIMO selectedPackage) {
      return selectedPackage;
    }
    return selected instanceof AbstractNode_LIMO node ? node.parent() : model.root();
  }

  /** @return the selected node of the tree of the model, null if nothing is selected or a member is */
  private AbstractNode_LIMO selectedNode() {
    return selectedElement() instanceof AbstractNode_LIMO node ? node : null;
  }

  private Object selectedElement() {
    TreePath path = tree.getSelectionPath();
    return path == null ? null : ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
  }

  private void startRenaming(AbstractNode_LIMO created) {
    TreePath path = new TreePath(treeModel.treeNodeOf(created).getPath());
    tree.expandPath(path.getParentPath());
    tree.setSelectionPath(path);
    tree.startEditingAtPath(path);
  }
}
