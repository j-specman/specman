package classman.app;

import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.shared.ClassKind_V001;

import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.List;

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
    Package_LIMO created = model.createPackage(targetPackage(), AppTexts.NEW_PACKAGE_NAME);
    startRenaming(created);
  }

  void createClassifier(ClassKind_V001 kind) {
    String name = AppTexts.newClassifierName(kind);
    startRenaming(model.createClassifier(targetPackage(), kind, name));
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
