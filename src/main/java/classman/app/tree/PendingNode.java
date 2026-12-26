package classman.app.tree;

import classman.model.live.Package_LIMO;

import java.util.function.Consumer;

/** The place in the tree for an element which isn't made yet: the user types its name there, and only a name makes the
 * element. It stands below the package which will contain it, and is not part of the model. */
public final class PendingNode {
  private final Package_LIMO parent;
  private final Consumer<String> whenNamed;

  /** @param parent the package whose last child the element will be
   * @param whenNamed makes the element with the name which the user typed */
  public PendingNode(Package_LIMO parent, Consumer<String> whenNamed) {
    this.parent = parent;
    this.whenNamed = whenNamed;
  }

  public Package_LIMO parent() {
    return parent;
  }

  void named(String name) {
    whenNamed.accept(name);
  }
}
