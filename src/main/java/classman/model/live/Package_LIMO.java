package classman.model.live;

import classman.model.live.event.ModelChange;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/** A package of the model tree. The root of the tree is a package too, its name is the name of the model. */
public class Package_LIMO extends Node_LIMO {
  private final List<Node_LIMO> children = new ArrayList<>();

  Package_LIMO(ClassmanModel_LIMO model, String id, String name) {
    super(model, id, name);
  }

  /** @return what lies in the package, in the order of the tree */
  public List<Node_LIMO> children() {
    return Collections.unmodifiableList(children);
  }

  @Override
  List<Node_LIMO> selfAndDescendants() {
    List<Node_LIMO> nodes = new ArrayList<>();
    nodes.add(this);
    for (Node_LIMO child : children) {
      nodes.addAll(child.selfAndDescendants());
    }
    return nodes;
  }

  /** Inserts the node, which must not lie in any package, and registers it and all below it by their IDs. */
  void insertInternal(int index, Node_LIMO child) {
    children.add(index, child);
    child.setParent(this);
    model().register(child);
    model().fire(ModelChange.added(child, this, index));
  }

  /** Takes the node out of the package and unregisters it and all below it. */
  void removeInternal(Node_LIMO child) {
    int index = children.indexOf(child);
    children.remove(index);
    child.setParent(null);
    model().unregister(child);
    model().fire(ModelChange.removed(child, this, index));
  }
}
