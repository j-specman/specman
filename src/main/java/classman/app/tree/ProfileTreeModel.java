package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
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
 * The tree of the profile for a JTree: a root with the given title, which is no element of the model and whose name can't
 * be changed, and below it the packages and stereotypes of the profile, each tree node carrying its element of the live
 * model. In every package the packages come first, then the stereotypes, each in the order of the model. Where a node
 * stands follows from the package which its element says it lies in.
 */
public class ProfileTreeModel extends DefaultTreeModel implements ModelListener, PendingRowHost {
  private static final String PACKAGE_PROPERTY = "parent";
  private static final String STEREOTYPE_PROPERTY = "profilePackage";

  private final ClassmanModel_LIMO model;
  private final Map<String, DefaultMutableTreeNode> treeNodesById = new HashMap<>();
  private final PendingRows pendingRows = new PendingRows(this);

  /** @param rootTitle the text of the root node */
  public ProfileTreeModel(ClassmanModel_LIMO model, String rootTitle) {
    super(new DefaultMutableTreeNode(rootTitle));
    this.model = model;
    buildBelow((DefaultMutableTreeNode) getRoot(), null);
    model.addListener(this);
  }

  /** Stops listening to the model, for a tree which isn't shown any more. */
  public void dispose() {
    model.removeListener(this);
  }

  private void buildBelow(DefaultMutableTreeNode parentNode, ProfilePackage_LIMO parent) {
    for (ProfilePackage_LIMO profilePackage : model.profilePackages()) {
      if (profilePackage.parent.get() == parent) {
        DefaultMutableTreeNode packageNode = createTreeNode(profilePackage);
        parentNode.add(packageNode);
        buildBelow(packageNode, profilePackage);
      }
    }
    for (Stereotype_LIMO stereotype : model.stereotypes()) {
      if (stereotype.profilePackage.get() == parent) {
        parentNode.add(createTreeNode(stereotype));
      }
    }
  }

  /** @return the tree node of the package or stereotype, null if the tree doesn't show it */
  public DefaultMutableTreeNode treeNodeOf(AbstractElement_LIMO element) {
    return treeNodesById.get(element.id());
  }

  /** Puts the place of a new package or stereotype at the end of the package which the pending node names, or of the top
   * level. Another place which is there is taken out first.
   * @return the tree node of the place */
  @Override
  public DefaultMutableTreeNode addPending(PendingNode pending) {
    return pendingRows.add(nodeOfPackage((ProfilePackage_LIMO) pending.parent()), pending);
  }

  /** Takes the place of a new element out of the tree, if there is one. */
  @Override
  public void removePending() {
    pendingRows.remove();
  }

  /** The user has edited the text of a node in place: the package or stereotype gets the new name, and the tree learns about
   * it from the model. An empty name is refused. The name typed into the place of a new element makes it, and with an
   * empty name there is none; the place is gone either way. */
  @Override
  public void valueForPathChanged(TreePath path, Object newValue) {
    Object userObject = ((DefaultMutableTreeNode) path.getLastPathComponent()).getUserObject();
    String newName = String.valueOf(newValue).trim();
    if (pendingRows.handleNamed(userObject, newName) || newName.isEmpty()) {
      return;
    }
    if (userObject instanceof Stereotype_LIMO stereotype) {
      stereotype.name.set(newName);
    }
    else if (userObject instanceof ProfilePackage_LIMO profilePackage) {
      profilePackage.name.set(newName);
    }
  }

  @Override
  public void modelChanged(List<ModelChange> changes) {
    for (ModelChange change : changes) {
      if (!(change.element() instanceof Stereotype_LIMO) && !(change.element() instanceof ProfilePackage_LIMO)) {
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
    if (treeNode == null) {
      return;
    }
    String property = change.property().name();
    if (property.equals(PACKAGE_PROPERTY) || property.equals(STEREOTYPE_PROPERTY)) {
      removeNodeFromParent(treeNode);
      insertInPlace(treeNode);
    }
    else {
      nodeChanged(treeNode);
    }
  }

  private void applyAdded(ModelChange change) {
    if (treeNodesById.containsKey(change.element().id())) {
      return;
    }
    insertInPlace(createTreeNode(change.element()));
  }

  private void applyRemoved(ModelChange change) {
    DefaultMutableTreeNode treeNode = treeNodesById.get(change.element().id());
    if (treeNode != null) {
      forgetBelow(treeNode);
      removeNodeFromParent(treeNode);
    }
  }

  private void forgetBelow(DefaultMutableTreeNode treeNode) {
    Enumeration<?> below = treeNode.depthFirstEnumeration();
    while (below.hasMoreElements()) {
      Object userObject = ((DefaultMutableTreeNode) below.nextElement()).getUserObject();
      if (userObject instanceof AbstractElement_LIMO element) {
        treeNodesById.remove(element.id());
      }
    }
  }

  private DefaultMutableTreeNode createTreeNode(AbstractElement_LIMO element) {
    DefaultMutableTreeNode treeNode = new DefaultMutableTreeNode(element);
    treeNodesById.put(element.id(), treeNode);
    return treeNode;
  }

  /** Puts the node below the node of the package its element lies in, in its place among the others there. */
  private void insertInPlace(DefaultMutableTreeNode treeNode) {
    AbstractElement_LIMO element = (AbstractElement_LIMO) treeNode.getUserObject();
    DefaultMutableTreeNode parentNode = nodeOfPackage(packageOf(element));
    insertNodeInto(treeNode, parentNode, placeOf(element, parentNode));
  }

  private static ProfilePackage_LIMO packageOf(AbstractElement_LIMO element) {
    return element instanceof Stereotype_LIMO stereotype ? stereotype.profilePackage.get()
      : ((ProfilePackage_LIMO) element).parent.get();
  }

  private DefaultMutableTreeNode nodeOfPackage(ProfilePackage_LIMO profilePackage) {
    DefaultMutableTreeNode node = profilePackage == null ? null : treeNodesById.get(profilePackage.id());
    return node == null ? (DefaultMutableTreeNode) getRoot() : node;
  }

  /** @return the index among the children of the node where the element goes: the packages stand before the stereotypes,
   * and each kind in the order of the model. The place of a new element stays last. */
  private int placeOf(AbstractElement_LIMO element, DefaultMutableTreeNode parentNode) {
    for (int index = 0; index < parentNode.getChildCount(); index++) {
      Object sibling = ((DefaultMutableTreeNode) parentNode.getChildAt(index)).getUserObject();
      if (sibling instanceof PendingNode || isBefore(element, (AbstractElement_LIMO) sibling)) {
        return index;
      }
    }
    return parentNode.getChildCount();
  }

  private boolean isBefore(AbstractElement_LIMO element, AbstractElement_LIMO sibling) {
    boolean isPackage = element instanceof ProfilePackage_LIMO;
    if (isPackage != sibling instanceof ProfilePackage_LIMO) {
      return isPackage;
    }
    return isPackage ? model.profilePackages().indexOf(element) < model.profilePackages().indexOf(sibling)
      : model.stereotypes().indexOf(element) < model.stereotypes().indexOf(sibling);
  }
}
