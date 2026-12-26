package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelLoader;
import classman.model.live.io.ModelLoadException;
import common.file.WorkingCopyFiles;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.time.LocalDateTime;
import java.time.ZoneId;
import java.time.format.DateTimeFormatter;

/** Chooses a model file and loads it, telling the user what is wrong if it can't be loaded. */
final class ModelFileOpener {
  private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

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

  /**
   * Finds out which file the model is read from: the model file, or its working copy if that holds other content, because
   * then the user or an agent changed the model without saving it, and the user is asked which of them counts.
   * @return the model file or its working copy, null if the user gave up
   */
  static Path chooseSource(Component parent, Path file) {
    Path workingCopy = WorkingCopyFiles.workingCopyFor(file.toFile()).toPath();
    if (!differsFromFile(workingCopy, file)) {
      return file;
    }
    String message = String.format(AppTexts.WORKING_COPY_FOUND, file.getFileName(), timeOf(file), timeOf(workingCopy));
    int choice = JOptionPane.showConfirmDialog(parent, message, AppTexts.WORKING_COPY_FOUND_TITLE,
      JOptionPane.YES_NO_CANCEL_OPTION);
    return switch (choice) {
      case JOptionPane.YES_OPTION -> workingCopy;
      case JOptionPane.NO_OPTION -> file;
      default -> null;
    };
  }

  private static boolean differsFromFile(Path workingCopy, Path file) {
    try {
      return Files.exists(workingCopy) && !Files.readString(workingCopy).equals(Files.readString(file));
    }
    catch (IOException e) {
      return false;
    }
  }

  private static String timeOf(Path file) {
    Instant modified = Instant.ofEpochMilli(file.toFile().lastModified());
    return TIME_FORMAT.format(LocalDateTime.ofInstant(modified, ZoneId.systemDefault()));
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
