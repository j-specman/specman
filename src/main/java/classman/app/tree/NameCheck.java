package classman.app.tree;

/** Says whether a name which the user has typed into a tree is allowed, so that the user can go on typing if it isn't. */
public interface NameCheck {
  /** @param edited the element which is renamed, or the {@link PendingNode} for the place of a new one
   * @param newName the name as typed, without blanks around it, not empty
   * @return what is wrong with the name, null if it is allowed */
  String problemOf(Object edited, String newName);
}
