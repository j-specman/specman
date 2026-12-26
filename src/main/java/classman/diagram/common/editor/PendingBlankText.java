package classman.diagram.common.editor;

import java.util.function.Consumer;

/** The blank row for a text, a stereotype or a type, which is put into an element while the text is typed. It is part of the
 * picture, not of the diagram: it is taken away again before anything is written, and when it is dropped. An element
 * which has a stereotype already can be given a blank row too, which takes the place of the stereotype until the row is
 * done with. */
public class PendingBlankText {
  private final String blank;
  private Consumer<String> setter;
  private String replaced;

  /** @param blank the text which stands for the blank row, empty for a row which shows only its brackets or prefix */
  public PendingBlankText(String blank) {
    this.blank = blank;
  }

  /** Puts the blank row in the place of the text of an element, which comes back when the row is taken away.
   * @param current the text which the element has, null if it has none
   * @param textSetter puts a text into the element, null for none */
  public void replace(String current, Consumer<String> textSetter) {
    discard();
    replaced = current;
    setter = textSetter;
    setter.accept(blank);
  }

  /** Takes the blank row away again if it is still there, and gives the element back the text which it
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
