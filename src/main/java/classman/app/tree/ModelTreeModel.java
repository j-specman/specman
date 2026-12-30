package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.event.ModelChange;
import classman.model.live.event.ModelListener;

import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.DefaultTreeModel;
import javax.swing.tree.TreePath;
import java.util.Enumeration;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;

/**
 * The tree of the model for a JTree: the root package with the packages, classes and diagrams below it, and below each
 * class its members and the relations which start at it, each tree node carrying its element of the live model. It is
 * the first listener of the model and applies each change of a bundle to its own nodes one after the other, so the tree
 * always gets events which fit what it shows.
 */
public class ModelTreeModel extends DefaultTreeModel implements ModelListener, PendingRowHost {
  private final ClassmanModel_LIMO model;
  private final Map<String, DefaultMutableTreeNode> treeNodesById = new HashMap<>();
  private final PendingRows pendingRows = new PendingRows(this);
  private BiConsumer<AbstractNode_LIMO, String> renamer = (node, name) -> node.name.set(name);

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

  /** Puts the place of a new element below the package, as its last child, for the user to type the name into. Another
   * place which is there is taken out first.
   * @return the tree node of the place */
  @Override
  public DefaultMutableTreeNode addPending(PendingNode pending) {
    return pendingRows.add(treeNodesById.get(pending.parent().id()), pending);
  }

  /** Takes the place of a new element out of the tree, if there is one. */
  @Override
  public void removePending() {
    pendingRows.remove();
  }

  /** The user has edited the text of a node in place: the model gets the new name, and the tree learns about it like
   * every other listener, from the model. An empty name is refused. The name typed into the place of a new element
   * makes the element, and with an empty name there is none; the place is gone either way. */
  @Override
  public void valueForPathChanged(TreePath path, Object newValue) {
    Object userObject = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    String newName = String.valueOf(newValue).trim();
    if (pendingRows.handleNamed(userObject, newName)) {
      return;
    }
    if (userObject instanceof AbstractNode_LIMO node && !newName.isEmpty()) {
      renamer.accept(node, newName);
    }
  }

  /** @param renamer gives a node the new name which the user has typed in the tree, which it does by setting the name as
   * long as nothing else is said */
  public void renameWith(BiConsumer<AbstractNode_LIMO, String> renamer) {
    this.renamer = renamer;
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
    if (change.element() instanceof Relation_LIMO relation && change.property() == relation.fromId) {
      moveRelationNode(relation);
      return;
    }
    DefaultMutableTreeNode treeNode = treeNodeOf(change.element());
    if (treeNode != null) {
      nodeChanged(treeNode);
    }
    if (isNameChange(change)) {
      showRelationsAgain();
    }
  }

  private static boolean isNameChange(ModelChange change) {
    return change.element() instanceof AbstractNode_LIMO node && change.property() == node.name
      || change.element() instanceof AbstractMember_LIMO member && change.property() == member.name;
  }

  /** The text of a relation tells the names of its ends, so it is written again when one of them is renamed. */
  private void showRelationsAgain() {
    for (Relation_LIMO relation : model.relations()) {
      DefaultMutableTreeNode treeNode = treeNodeOf(relation);
      if (treeNode != null) {
        nodeChanged(treeNode);
      }
    }
  }

  /** The relation starts somewhere else now: its node moves to the class there. */
  private void moveRelationNode(Relation_LIMO relation) {
    DefaultMutableTreeNode treeNode = treeNodeOf(relation);
    if (treeNode != null && treeNode.getParent() != null) {
      treeNodesById.remove(relation.id());
      removeNodeFromParent(treeNode);
    }
    insertRelationNode(relation);
  }

  private void applyAdded(ModelChange change) {
    AbstractElement_LIMO element = change.element();
    if (element instanceof Relation_LIMO relation) {
      insertRelationNode(relation);
      return;
    }
    boolean isShown = change.parent() instanceof Package_LIMO && element instanceof AbstractNode_LIMO
      || change.parent() instanceof Classifier_LIMO && element instanceof AbstractMember_LIMO;
    if (!isShown || treeNodesById.containsKey(element.id())) {
      return;
    }
    DefaultMutableTreeNode parentNode = treeNodesById.get(change.parent().id());
    DefaultMutableTreeNode treeNode = createSubtree(element);
    insertNodeInto(treeNode, parentNode, Math.min(change.index(), parentNode.getChildCount()));
  }

  /** Puts the node of the relation below the class it starts at, after the members and the relations before it. Nothing
   * happens if the tree doesn't show that class or the relation. */
  private void insertRelationNode(Relation_LIMO relation) {
    Classifier_LIMO source = relation.sourceClass();
    DefaultMutableTreeNode classNode = source == null ? null : treeNodesById.get(source.id());
    if (classNode == null || treeNodesById.containsKey(relation.id()) || !model.relations().contains(relation)) {
      return;
    }
    DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(relation);
    treeNodesById.put(relation.id(), treeNode);
    insertNodeInto(treeNode, classNode, Math.min(indexOfRelationBelow(source, relation), classNode.getChildCount()));
  }

  /** @return the place of the relation among the children of its class: the members come first, then the relations in the
   * order of the model */
  private int indexOfRelationBelow(Classifier_LIMO source, Relation_LIMO relation) {
    int index = source.members().size();
    for (Relation_LIMO other : model.relations()) {
      if (other == relation) {
        break;
      }
      if (other.sourceClass() == source && treeNodesById.containsKey(other.id())) {
        index++;
      }
    }
    return index;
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
      for (Relation_LIMO relation : model.relations()) {
        if (relation.sourceClass() == classifier) {
          DefaultMutableTreeNode relationNode = new DefaultMutableTreeNode(relation);
          treeNodesById.put(relation.id(), relationNode);
          treeNode.add(relationNode);
        }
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
