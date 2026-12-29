package classman.app.tree;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;
import java.awt.Toolkit;
import java.util.function.Predicate;

/** Lets only the text in which the predicate accepts, whether typed or pasted, into a text field. What it refuses is
 * refused as a whole, and the user hears a beep. The text which a field is given before the filter is installed is not
 * checked. */
public final class TypingFilter extends DocumentFilter {
  private final Predicate<String> isAcceptable;

  /** @param isAcceptable tells for the text which is about to be put in whether it may, not for the text of the field */
  public TypingFilter(Predicate<String> isAcceptable) {
    this.isAcceptable = isAcceptable;
  }

  @Override
  public void insertString(FilterBypass fb, int offset, String string, AttributeSet attr) throws BadLocationException {
    if (accepts(string)) {
      super.insertString(fb, offset, string, attr);
    }
  }

  @Override
  public void replace(FilterBypass fb, int offset, int length, String text, AttributeSet attrs)
    throws BadLocationException {
    if (accepts(text)) {
      super.replace(fb, offset, length, text, attrs);
    }
  }

  private boolean accepts(String text) {
    if (text == null || text.isEmpty() || isAcceptable.test(text)) {
      return true;
    }
    Toolkit.getDefaultToolkit().beep();
    return false;
  }
}
