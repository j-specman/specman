package classman.app.tree;

import classman.model.live.AbstractElement_LIMO;

import java.util.function.Consumer;

/** The place in a tree for an element which isn't made yet: the user types its name there, and only a name makes the
 * element. It stands as the last child of the node of the element which will contain it, and is not part of the model. */
public final class PendingNode {
  private final AbstractElement_LIMO parent;
  private final Consumer<String> whenNamed;
  private final boolean isProfilePackage;

  /** @param parent the package whose last child the element will be
   * @param whenNamed makes the element with the name which the user typed */
  public PendingNode(AbstractElement_LIMO parent, Consumer<String> whenNamed) {
    this(parent, whenNamed, false);
  }

  private PendingNode(AbstractElement_LIMO parent, Consumer<String> whenNamed, boolean isProfilePackage) {
    this.parent = parent;
    this.whenNamed = whenNamed;
    this.isProfilePackage = isProfilePackage;
  }

  /** The place of a new package of the profile, whose name has other rules than the name of a stereotype.
   * @param parent the package of the profile whose last child the new one will be, null for the top level */
  public static PendingNode forProfilePackage(AbstractElement_LIMO parent, Consumer<String> whenNamed) {
    return new PendingNode(parent, whenNamed, true);
  }

  /** @return whether the place is for a package of the profile, else for a stereotype */
  public boolean isProfilePackage() {
    return isProfilePackage;
  }

  /** For a tree whose root is no element, like the one of the profile: the element stands below the root, as a new
   * stereotype does on the top level. */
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
