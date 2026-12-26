package classman.diagram.common.editor;

import javax.swing.text.AttributeSet;
import javax.swing.text.BadLocationException;
import javax.swing.text.DocumentFilter;

/** Runs an action right after every change of the text, still before the caret is placed again: the action can align
 * the paragraphs, so that the caret of a new line is drawn where the line will stand, and not where the line stood. */
public class AfterChangeFilter extends DocumentFilter {
  private final Runnable afterChange;

  /** @param afterChange is run after the text has changed, outside of the notification of the listeners */
  public AfterChangeFilter(Runnable afterChange) {
    this.afterChange = afterChange;
  }

  @Override
  public void insertString(FilterBypass bypass, int offset, String text, AttributeSet attributes)
      throws BadLocationException {
    super.insertString(bypass, offset, text, attributes);
    afterChange.run();
  }

  @Override
  public void remove(FilterBypass bypass, int offset, int length) throws BadLocationException {
    super.remove(bypass, offset, length);
    afterChange.run();
  }

  @Override
  public void replace(FilterBypass bypass, int offset, int length, String text, AttributeSet attributes)
      throws BadLocationException {
    super.replace(bypass, offset, length, text, attributes);
    afterChange.run();
  }
}
