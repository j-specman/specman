package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import common.file.AtomicTextFile;

import javax.swing.JFileChooser;
import javax.swing.JOptionPane;
import javax.swing.filechooser.FileNameExtensionFilter;
import java.awt.Component;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/** Writes the model to its file, telling the user if that fails. The old file stays as it was until the new one is complete. */
final class ModelFileSaver {
  private ModelFileSaver() {
  }

  /** Asks the user where to write the model, and whether to replace a file which is there already.
   * @param current the file which the model has now, null if it has none, which is offered first
   * @return the file, with the extension clm, null if the user gave up */
  static Path chooseFile(Component parent, Path current) {
    JFileChooser chooser = new JFileChooser();
    chooser.setDialogTitle(AppTexts.SAVE_AS_TITLE);
    chooser.setFileFilter(new FileNameExtensionFilter(AppTexts.FILE_FILTER, "clm"));
    if (current != null) {
      chooser.setSelectedFile(current.toFile());
    }
    if (chooser.showSaveDialog(parent) != JFileChooser.APPROVE_OPTION) {
      return null;
    }
    Path file = withExtension(chooser.getSelectedFile().toPath());
    boolean isReplacing = Files.exists(file) && !file.equals(current);
    if (isReplacing && JOptionPane.showConfirmDialog(parent, AppTexts.overwriteQuestion(file.toString()),
      AppTexts.OVERWRITE_TITLE, JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE) != JOptionPane.YES_OPTION) {
      return null;
    }
    return file;
  }

  private static Path withExtension(Path file) {
    String name = file.getFileName().toString();
    return name.toLowerCase().endsWith(".clm") ? file : file.resolveSibling(name + ".clm");
  }

  /** @return true if the file has been written */
  static boolean save(Component parent, ClassmanModel_LIMO model, Path file) {
    try {
      AtomicTextFile.write(file, ModelFileText.of(model));
      return true;
    }
    catch (IOException e) {
      JOptionPane.showMessageDialog(parent, file + "\n" + e.getMessage(), AppTexts.SAVE_FAILED, JOptionPane.ERROR_MESSAGE);
      return false;
    }
  }
}
