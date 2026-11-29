package specman.editarea.image.classman;

import specman.editarea.image.SourceValidator;

import static specman.editarea.image.classman.ClassmanForms.forms;
import static specman.i18n.Messages.i18n;

/** The rules Classman diagram source must follow to be accepted by Specman. A diagram without content is rendered as
 * a tiny empty picture, which the user could hardly find and click again. */
public class ClassmanSourceValidator implements SourceValidator {
  public static final String BACKTICK_MESSAGE_KEY = "msg.classman.backtick";

  /** @return a message telling the user what is wrong with the source, or null if it is fine */
  @Override
  public String problemOf(String source) {
    if (source.indexOf('`') >= 0) {
      return i18n(BACKTICK_MESSAGE_KEY);
    }
    return forms().problemOf(source);
  }
}
