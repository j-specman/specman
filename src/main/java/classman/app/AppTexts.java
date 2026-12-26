package classman.app;

import classman.model.v001.shared.ClassKind_V001;

/** The texts of the application window. They are in one place so that they can be moved to a bundle when Classman is translated. */
final class AppTexts {
  static final String PRODUCT = "Classman 1.0.0";
  static final String UNTITLED = "Untitled";
  static final String NEW_MODEL_NAME = "New model";
  static final String PROFILE = "Profile";
  static final String GROUP_FILE = "File";
  static final String GROUP_EDIT = "Edit";
  static final String GROUP_CHANGES = "Changes";
  static final String UNDO = "Undo";
  static final String REDO = "Redo";
  static final String NEW_PACKAGE = "New package";
  static final String NEW_CLASS = "New class";
  static final String NEW_INTERFACE = "New interface";
  static final String NEW_ENUM = "New enum";
  static final String NEW_CLASS_DIAGRAM = "New class diagram";
  static final String DELETE = "Delete";
  static final String RENAME = "Rename";

  static final String NEW_MODEL = "New";
  static final String SAVE_AS = "Save as...";
  static final String SAVE_AS_TITLE = "Save the model as";
  static final String UNSAVED_TITLE = "Unsaved changes";
  static final String DONT_SAVE = "Don't save";
  static final String OVERWRITE_TITLE = "File exists";

  /** @param name the name of the model file, or of the model if it has none yet */
  static String unsavedQuestion(String name) {
    return "Save the changes to " + name + "?";
  }

  static String overwriteQuestion(String file) {
    return file + " exists already. Replace it?";
  }

  static final String OPEN = "Open...";
  static final String SAVE = "Save";
  static final String CHANGE_MODE = "Change mode";
  static final String DIAGRAM_AREA_HINT = "Double-click a diagram in the model tree to open it.";
  static final String CLOSE_DIAGRAM = "Close";
  static final String DETACH_DIAGRAM = "Open in own window";
  static final String DOCK_DIAGRAM = "Back to main window";
  static final String DIAGRAM_EMPTY = "The diagram has no content.";
  static final String CLASS_DIAGRAM_ERROR = "The class diagram cannot be shown:";
  static final String SEQUENCE_DIAGRAM_ERROR = "The sequence diagram cannot be shown:";
  static final String SKETCH_DIAGRAM_ERROR = "The sketch diagram cannot be shown:";
  static final String FILE_FILTER = "Classman models (*.clm)";
  static final String OPEN_FAILED = "The model can't be opened";
  static final String SAVE_FAILED = "The model can't be saved";
  static final String WORKING_COPY_FAILED = "The working copy can't be written";
  static final String RELOAD_FAILED = "The changed working copy can't be loaded";
  static final String WORKING_COPY_FOUND_TITLE = "Working copy found";
  /** Arguments: the name of the model file, the time of the file, the time of the working copy. */
  static final String WORKING_COPY_FOUND = "There is a working copy of %s with changes which were not saved.\n\n"
    + "Model file: %s\nWorking copy: %s\n\nContinue with the working copy? No discards it.";
  static final String CANCEL = "Cancel";
  static final String OPEN_RECENT = "Open recent";
  static final String EXIT = "Exit";
  static final String DELETION_ALSO = "This also deletes:";
  static final String DELETION_INSIDE = "Inside";
  static final String DELETION_RELATIONS = "Relations";
  static final String DELETION_LINKS = "Association class links";
  static final String DELETION_PLACEMENTS = "Placements in diagrams";

  /** @param kind the word for what is deleted, like class */
  static String deletionQuestion(String kind, String name) {
    return "Delete " + kind + " \"" + name + "\"?";
  }

  /** @return the text of the small window which follows the mouse while several classes are dragged */
  static String draggedClasses(int count) {
    return count + " classes";
  }

  static String deletionQuestionMany(int count) {
    return "Delete " + count + " elements?";
  }

  /** @return the heading of a group of what a deletion takes along, like Relations (2) */
  static String deletionHeading(String title, int count) {
    return title + " (" + count + ")";
  }

  static String deletionMore(int count) {
    return "and " + count + " more";
  }

  private AppTexts() {
  }
}
