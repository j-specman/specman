package classman.app.tree;

/** What a change set did to an element of the model tree: it added or removed the element, or changed one of its texts,
 * like its name. */
final class TreeMark {
  private final String changeSet;
  private final boolean isRemoval;

  TreeMark(String changeSet, boolean isRemoval) {
    this.changeSet = changeSet;
    this.isRemoval = isRemoval;
  }

  String changeSet() {
    return changeSet;
  }

  /** @return whether the element is marked as removed, which is shown struck through */
  boolean isRemoval() {
    return isRemoval;
  }
}
