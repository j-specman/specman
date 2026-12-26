package classman.app;

import java.nio.file.Path;
import java.util.function.Consumer;

/** What the user can do with the file of a model: the actions which the ribbon bar and the menu of the main window start. */
final class FileActions {
  final Runnable newModel;
  final Runnable open;
  final Consumer<Path> openRecent;
  final Runnable save;
  final Runnable saveAs;
  final Runnable exit;

  /**
   * @param newModel starts an empty model
   * @param open lets the user choose a model file to open
   * @param openRecent opens the file, which the user chose among the last ones
   * @param save writes the model to its file, or asks where to write it if it has none yet
   * @param saveAs asks where to write the model
   * @param exit leaves Classman
   */
  FileActions(Runnable newModel, Runnable open, Consumer<Path> openRecent, Runnable save, Runnable saveAs, Runnable exit) {
    this.newModel = newModel;
    this.open = open;
    this.openRecent = openRecent;
    this.save = save;
    this.saveAs = saveAs;
    this.exit = exit;
  }
}
