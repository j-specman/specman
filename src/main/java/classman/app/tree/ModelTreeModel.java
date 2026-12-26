package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The tree of the model for a JTree: the root package with the packages, classes and diagrams below it, and the members
 * below their classes, each tree node carrying its element of the live model. It is the first listener of the model and
 * applies each change of a bundle to its own nodes one after the other, so the tree always gets events which fit what it
 * shows.
 */
public class ModelTreeModel extends DefaultTreeModel implements ModelListener {
  private final ClassmanModel_LIMO model;
  private final Map<String, DefaultMutableTreeNode> treeNodesById = new HashMap<>();

  public ModelTreeModel(ClassmanModel_LIMO model) {
    super(new DefaultMutableTreeNode(model.root()));
    this.model = model;
    DefaultMutableTreeNode rootNode = (DefaultMutableTreeNode) getRoot();
    treeNodesById.put(model.root().id(), rootNode);
    addChildren(rootNode, model.root());
    model.addListener(this);
  }

  /** Stops listening to the model, for a tree which isn't shown any more. */
  public void dispose() {
    model.removeListener(this);
  }

  /** @return the tree node of the element, null if the tree doesn't show it */
  public DefaultMutableTreeNode treeNodeOf(AbstractElement_LIMO element) {
    return treeNodesById.get(element.id());
  }

  /** The user has edited the text of a node in place: the model gets the new name, and the tree learns about it like
   * every other listener, from the model. An empty name is refused. */
  @Override
  public void valueForPathChanged(TreePath path, Object newValue) {
    Object userObject = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    String newName = String.valueOf(newValue).trim();
    if (userObject instanceof AbstractNode_LIMO node && !newName.isEmpty()) {
      node.name.set(newName);
    }
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    for (ModelChange change : changes) {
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
    AbstractElement_LIMO element = change.element();
    boolean isShown = change.parent() instanceof Package_LIMO && element instanceof AbstractNode_LIMO
      || change.parent() instanceof Classifier_LIMO && element instanceof AbstractMember_LIMO;
    if (!isShown || treeNodesById.containsKey(element.id())) {
      return;
    }
    DefaultMutableTreeNode parentNode = treeNodesById.get(change.parent().id());
    DefaultMutableTreeNode treeNode = createSubtree(element);
    insertNodeInto(treeNode, parentNode, Math.min(change.index(), parentNode.getChildCount()));
  }

  private void applyRemoved(ModelChange change) {
    DefaultMutableTreeNode treeNode = treeNodeOf(change.element());
    if (treeNode == null || treeNode.getParent() == null) {
      return;
    }
    unregisterSubtree(treeNode);
    removeNodeFromParent(treeNode);
  }

  private DefaultMutableTreeNode createSubtree(AbstractElement_LIMO element) {
    DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(element);
    treeNodesById.put(element.id(), treeNode);
    if (element instanceof Package_LIMO packageNode) {
      addChildren(treeNode, packageNode);
    }
    else if (element instanceof Classifier_LIMO classifier) {
      for (AbstractMember_LIMO member : classifier.members()) {
        treeNode.add(createSubtree(member));
      }
    }
    return treeNode;
  }

  private void addChildren(DefaultMutableTreeNode treeNode, Package_LIMO packageNode) {
    for (AbstractNode_LIMO child : packageNode.children()) {
      treeNode.add(createSubtree(child));
    }
  }

  private void unregisterSubtree(DefaultMutableTreeNode treeNode) {
    Enumeration<?> nodes = treeNode.depthFirstEnumeration();
    while (nodes.hasMoreElements()) {
      DefaultMutableTreeNode each = (DefaultMutableTreeNode) nodes.nextElement();
      treeNodesById.remove(((AbstractElement_LIMO) each.getUserObject()).id());
    }
  }
}
