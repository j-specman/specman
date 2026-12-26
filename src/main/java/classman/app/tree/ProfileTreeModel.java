package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tree of the profile for a JTree: a root with the given title, which is no element of the model and whose name can't
 * be changed, and the stereotypes below it, each tree node carrying its stereotype of the live model.
 */
public class ProfileTreeModel extends DefaultTreeModel implements ModelListener {
  private final ClassmanModel_LIMO model;
  private final Map<String, DefaultMutableTreeNode> treeNodesById = new HashMap<>();

  /** @param rootTitle the text of the root node */
  public ProfileTreeModel(ClassmanModel_LIMO model, String rootTitle) {
    super(new DefaultMutableTreeNode(rootTitle));
    this.model = model;
    DefaultMutableTreeNode rootNode = (DefaultMutableTreeNode) getRoot();
    for (Stereotype_LIMO stereotype : model.stereotypes()) {
      rootNode.add(createTreeNode(stereotype));
    }
    model.addListener(this);
  }

  /** Stops listening to the model, for a tree which isn't shown any more. */
  public void dispose() {
    model.removeListener(this);
  }

  /** @return the tree node of the stereotype, null if the tree doesn't show it */
  public DefaultMutableTreeNode treeNodeOf(AbstractElement_LIMO stereotype) {
    return treeNodesById.get(stereotype.id());
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    for (ModelChange change : changes) {
      if (!(change.element() instanceof Stereotype_LIMO)) {
        continue;
      }
      switch (change.type()) {
        case CHANGED -> applyChanged(change);
        case ADDED -> applyAdded(change);
        case REMOVED -> applyRemoved(change);
      }
    }
  }

  private void applyChanged(ModelChange change) {
    DefaultMutableTreeNode treeNode = treeNodeOf(change.element());
    if (treeNode != null) {
      nodeChanged(treeNode);
    }
  }

  private void applyAdded(ModelChange change) {
    if (treeNodesById.containsKey(change.element().id())) {
      return;
    }
    DefaultMutableTreeNode rootNode = (DefaultMutableTreeNode) getRoot();
    insertNodeInto(createTreeNode((Stereotype_LIMO) change.element()), rootNode,
      Math.min(change.index(), rootNode.getChildCount()));
  }

  private void applyRemoved(ModelChange change) {
    DefaultMutableTreeNode treeNode = treeNodesById.remove(change.element().id());
    if (treeNode != null) {
      removeNodeFromParent(treeNode);
    }
  }

  private DefaultMutableTreeNode createTreeNode(Stereotype_LIMO stereotype) {
    DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(stereotype);
    treeNodesById.put(stereotype.id(), treeNode);
    return treeNode;
  }
}
