package classman.app;

import javax.swing.JOptionPane;
import java.awt.Component;

/** Asks the user what to do with changes which are not saved when the model is about to be left. */
final class SaveChangesPrompt {
  enum Answer { SAVE, DISCARD, CANCEL }

  private SaveChangesPrompt() {
  }

  /** @param name the name of the model file, or of the model if it has none yet */
  static Answer ask(Component parent, String name) {
    Object[] buttons = {AppTexts.SAVE, AppTexts.DONT_SAVE, AppTexts.CANCEL};
    int choice = JOptionPane.showOptionDialog(parent, AppTexts.unsavedQuestion(name), AppTexts.UNSAVED_TITLE,
      JOptionPane.YES_NO_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE, null, buttons, AppTexts.SAVE);
    return switch (choice) {
      case 0 -> Answer.SAVE;
      case 1 -> Answer.DISCARD;
      default -> Answer.CANCEL;
    };
  }
}
