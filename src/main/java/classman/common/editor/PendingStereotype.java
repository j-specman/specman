package classman.common.editor;

import java.util.function.Consumer;

/** The blank row for a stereotype which is put into an element while the stereotype is typed. It is part of the
 * picture, not of the diagram: it is taken away again before anything is written, and when it is dropped. An element
 * which has a stereotype already can be given a blank row too, which takes the place of the stereotype until the row is
 * done with. */
public class PendingStereotype {
  private Consumer<String> setter;
  private String replaced;

  /** Puts the blank row in the place of the stereotype of an element, which comes back when the row is taken away.
   * @param current the stereotype which the element has, null if it has none
   * @param stereotypeSetter puts a stereotype into the element, null for none */
  public void replace(String current, Consumer<String> stereotypeSetter) {
    discard();
    replaced = current;
    setter = stereotypeSetter;
    setter.accept("");
  }

  /** Takes the blank row away again if it is still there, and gives the element back the stereotype which it
   * replaced, if any.
   * @return true if there was one */
  public boolean discard() {
    if (setter == null) {
      return false;
    }
    setter.accept(replaced);
    setter = null;
    replaced = null;
    return true;
  }
}
