package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelSaver;
import common.file.AtomicTextFile;

import javax.swing.JOptionPane;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Path;

/** Writes the model to its file, telling the user if that fails. The old file stays as it was until the new one is complete. */
final class ModelFileSaver {
  private ModelFileSaver() {
  }

  /** @return true if the file has been written */
  static boolean save(Component parent, ClassmanModel_LIMO model, Path file) {
    try {
      AtomicTextFile.write(file, LiveModelSaver.saveText(model));
      return true;
    }
    catch (IOException e) {
      JOptionPane.showMessageDialog(parent, file + "\n" + e.getMessage(), AppTexts.SAVE_FAILED, JOptionPane.ERROR_MESSAGE);
      return false;
    }
  }
}
