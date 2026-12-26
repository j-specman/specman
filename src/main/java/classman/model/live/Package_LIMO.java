package classman.model.live;

import java.util.ArrayList;
import java.util.List;

/** A package of the model tree. The root of the tree is a package too, its name is the name of the model. */
public class Package_LIMO extends AbstractNode_LIMO {
  private final ElementList<AbstractNode_LIMO> children;

  Package_LIMO(ClassmanModel_LIMO model, String id, String name) {
    super(model, id, name);
    this.children = new ElementList<>(model, this);
  }

  /** @return what lies in the package, in the order of the tree */
  public List<AbstractNode_LIMO> children() {
    return children.items();
  }

  ElementList<AbstractNode_LIMO> childList() {
    return children;
  }

  @Override
  List<AbstractElement_LIMO> selfAndDescendants() {
    List<AbstractElement_LIMO> elements = new ArrayList<>();
    elements.add(this);
    for (AbstractNode_LIMO child : children.items()) {
      elements.addAll(child.selfAndDescendants());
    }
    return elements;
  }
}
