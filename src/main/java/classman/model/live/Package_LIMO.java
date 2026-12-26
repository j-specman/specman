package classman.model.live;

import java.util.ArrayList;
import java.util.List;

/** A package of the model tree. The root of the tree is a package too, its name is the name of the model. */
public class Package_LIMO extends Node_LIMO {
  private final ElementList<Node_LIMO> children;

  Package_LIMO(ClassmanModel_LIMO model, String id, String name) {
    super(model, id, name);
    this.children = new ElementList<>(model, this);
  }

  /** @return what lies in the package, in the order of the tree */
  public List<Node_LIMO> children() {
    return children.items();
  }

  ElementList<Node_LIMO> childList() {
    return children;
  }

  @Override
  List<Element_LIMO> selfAndDescendants() {
    List<Element_LIMO> elements = new ArrayList<>();
    elements.add(this);
    for (Node_LIMO child : children.items()) {
      elements.addAll(child.selfAndDescendants());
    }
    return elements;
  }
}
