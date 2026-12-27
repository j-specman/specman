package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;

import java.util.function.Consumer;

/** The place in a tree for an element which isn't made yet: the user types its name there, and only a name makes the
 * element. It stands as the last child of the node of the element which will contain it, and is not part of the model. */
public final class PendingNode {
  private final AbstractElement_LIMO parent;
  private final Consumer<String> whenNamed;

  /** @param parent the package whose last child the element will be
   * @param whenNamed makes the element with the name which the user typed */
  public PendingNode(AbstractElement_LIMO parent, Consumer<String> whenNamed) {
    this.parent = parent;
    this.whenNamed = whenNamed;
  }

  /** For a tree whose root is no element, like the one of the profile: the element stands below the root. */
  public PendingNode(Consumer<String> whenNamed) {
    this(null, whenNamed);
  }

  /** @return the element whose last child the new one will be, null for the root of a tree which has no element for it */
  public AbstractElement_LIMO parent() {
    return parent;
  }

  void named(String name) {
    whenNamed.accept(name);
  }
}
