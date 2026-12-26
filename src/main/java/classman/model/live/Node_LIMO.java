package classman.model.live;

import classman.model.v001.shared.TextChangeModel_V001;

import java.util.List;

/** An element of the model tree, which has a name and lies in a package: a package, a class or a diagram. */
public abstract class Node_LIMO extends Element_LIMO {
  public final ModelProperty<String> name;
  /** Null if no change set changed the name. */
  public final ModelProperty<TextChangeModel_V001> nameChange;
  private Package_LIMO parent;

  Node_LIMO(ClassmanModel_LIMO model, String id, String name) {
    super(model, id);
    this.name = new ModelProperty<>(this, "name", name);
    this.nameChange = new ModelProperty<>(this, "nameChange", null);
  }

  /** @return the package which the node lies in, null for the root and for a node which is not in the model */
  public Package_LIMO parent() {
    return parent;
  }

  void setParent(Package_LIMO parent) {
    this.parent = parent;
  }

  /** @return the node and everything which lies below it, the node first */
  List<Node_LIMO> selfAndDescendants() {
    return List.of(this);
  }

  /** @return true if the node is the other one or lies somewhere below it */
  public boolean isInsideOrSame(Node_LIMO other) {
    for (Node_LIMO node = this; node != null; node = node.parent) {
      if (node == other) {
        return true;
      }
    }
    return false;
  }
}
