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
  static final String DELETE = "Delete";
  static final String NEW_PACKAGE_NAME = "NewPackage";

  /** @return the name which a new class of the kind has until the user types another one */
  static String newClassifierName(ClassKind_V001 kind) {
    return switch (kind) {
      case CLASS -> "NewClass";
      case INTERFACE -> "NewInterface";
      case ENUM -> "NewEnum";
    };
  }
  static final String OPEN = "Open...";
  static final String SAVE = "Save";
  static final String CHANGE_MODE = "Change mode";
  static final String DIAGRAM_AREA_HINT = "The diagram editor will be here.";
  static final String FILE_FILTER = "Classman models (*.clm)";
  static final String OPEN_FAILED = "The model can't be opened";
  static final String SAVE_FAILED = "The model can't be saved";
  static final String WORKING_COPY_FAILED = "The working copy can't be written";
  static final String RELOAD_FAILED = "The changed working copy can't be loaded";
  static final String WORKING_COPY_FOUND_TITLE = "Working copy found";
  /** Arguments: the name of the model file, the time of the file, the time of the working copy. */
  static final String WORKING_COPY_FOUND = "There is a working copy of %s with changes which were not saved.\n\n"
    + "Model file: %s\nWorking copy: %s\n\nContinue with the working copy? No discards it.";

  private AppTexts() {
  }
}
