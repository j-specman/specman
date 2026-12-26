package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.ModelLoadException;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Chooses a model file and loads it, telling the user what is wrong if it can't be loaded. */
final class ModelFileOpener {
  private ModelFileOpener() {
  }

  /** @return the file which the user chose, null if the user gave up */
  static Path chooseFile(Component parent) {
    JFileChooser chooser = new JFileChooser();
    chooser.setFileFilter(new FileNameExtensionFilter(AppTexts.FILE_FILTER, "clm"));
    if (chooser.showOpenDialog(parent) != JFileChooser.APPROVE_OPTION) {
      return null;
    }
    return chooser.getSelectedFile().toPath();
  }

  /** @return the live model of the file, null if it couldn't be loaded, which the user has been told */
  static ClassmanModel_LIMO load(Component parent, Path file) {
    try {
      return LiveModelLoader.loadText(Files.readString(file));
    }
    catch (IOException e) {
      tell(parent, file + "\n" + e.getMessage());
    }
    catch (ModelLoadException e) {
      tell(parent, file + "\n\n" + e.getMessage());
    }
    return null;
  }

  private static void tell(Component parent, String message) {
    JOptionPane.showMessageDialog(parent, message, AppTexts.OPEN_FAILED, JOptionPane.ERROR_MESSAGE);
  }
}
