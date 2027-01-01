package classman.app;

import classman.ClassmanVersion;
import classman.model.v001.shared.ClassKind_V001;

/** The texts of the application window. They are in one place so that they can be moved to a bundle when Classman is translated. */
final class AppTexts {
  static final String PRODUCT = "Classman " + ClassmanVersion.getVersion();
  static final String UNTITLED = "Untitled";
  static final String NEW_MODEL_NAME = "New model";
  static final String PROFILE = "Profile";
  static final String GROUP_FILE = "File";
  static final String GROUP_EDIT = "Edit";
  static final String GROUP_CHANGES = "Changes";
  static final String HELP = "Help";
  static final String SETTINGS = "Settings";
  static final String ABOUT = "About Classman";
  static final String MODEL_VERSION = "Model version";
  static final String UNDO = "Undo";
  static final String REDO = "Redo";
  static final String NEW_PACKAGE = "New package";
  static final String NEW_ELEMENT = "New element";
  static final String NEW_DIAGRAM = "New diagram";
  static final String CLASS = "Class";
  static final String INTERFACE = "Interface";
  static final String ENUM = "Enum";
  static final String CLASS_DIAGRAM = "Class diagram";
  static final String SEQUENCE_DIAGRAM = "Sequence diagram";
  static final String SKETCH_DIAGRAM = "Sketch diagram";
  static final String SHOW_IN_DIAGRAM = "Show in diagram";

  /** @return the entry which shows an element in the one diagram where it appears */
  static String showInDiagram(String diagramName) {
    return SHOW_IN_DIAGRAM + " \"" + diagramName + "\"";
  }
  static final String NEW_STEREOTYPE = "New stereotype";
  static final String STEREOTYPE_PROPERTIES = "Properties...";
  static final String STEREOTYPE_NAME = "Name";
  static final String STEREOTYPE_LABEL = "Label";
  static final String STEREOTYPE_APPLIES_TO = "Applies to";
  static final String STEREOTYPE_TAG_KEYS = "Tag keys";
  static final String STEREOTYPE_NAME_EMPTY = "The name must not be empty.";
  static final String STEREOTYPE_LABEL_OR_ICON_MISSING = "Please enter a label or choose an SVG file as icon.";
  static final String STEREOTYPE_ICON_REQUIRED = "A stereotype for a sketch icon is only a picture, please choose an SVG file as icon.";
  static final String STEREOTYPE_ICON = "Icon";
  static final String STEREOTYPE_ICON_CHOOSE = "Choose SVG...";
  static final String STEREOTYPE_ICON_REMOVE = "Remove";
  static final String STEREOTYPE_NO_ICON = "none";
  static final String STEREOTYPE_ICON_BROKEN = "can not be shown";
  static final String STEREOTYPE_ICON_CAN_NOT_BE_SHOWN = "The icon of the stereotype is not an SVG which can be shown. Choose another or remove it.";
  static final String STEREOTYPE_ICON_NO_SVG = "It is no SVG which can be shown.";
  static final String SVG_FILTER = "SVG graphics (*.svg)";

  static String iconUnusable(String fileName, String reason) {
    return "The file " + fileName + " can not be used as icon: " + reason;
  }

  static String iconTooLarge(int kilobytes, int limitKilobytes) {
    return "The SVG has " + kilobytes + " KB. An icon is drawn tiny, more than " + limitKilobytes + " KB is a lot for it.";
  }

  static final String TAG_KEY_ADD = "Add";
  static final String TAG_KEY_REMOVE = "Remove";
  static final String TAG_KEY_UP = "Up";
  static final String TAG_KEY_DOWN = "Down";

  static String tagKeyInvalid(String key) {
    return "\"" + key + "\" is no tag key. A key is a name like OWNER or table-name.";
  }

  static String tagKeyTaken(String key) {
    return "The tag key \"" + key + "\" is in the list already.";
  }
  static final String NAME_REFUSED = "Name not allowed";
  static final String DELETE = "Delete";
  static final String CHANGE = "Change";
  static final String RENAME = "Rename";
  static final String OPEN_DIAGRAM = "Open";
  static final String COPY = "Copy";
  static final String PASTE = "Paste";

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
  static final String TRACK_CHANGES = "Track changes";
  static final String TRACK_CHANGES_TIP = "Mark what you change in the diagrams with the change set";
  static final String CHANGE_SET = "Change Set";
  static final String AUTOSAVE_TIP = "Auto-save: write the working copy automatically";
  static final String AUTOSAVE_OFF = "Off";
  static final String AUTOSAVE_5_SECONDS = "5 sec";
  static final String AUTOSAVE_1_MINUTE = "1 min";
  static final String AUTOSAVE_15_MINUTES = "15 min";
  static final String AUTOLOAD_TIP = "Auto-load: load changes of the working copy automatically";
  static final String CHANGE_SET_TIP = "Choose the change set whose marks are written";
  static final String ACCEPT_CHANGES = "Accept";
  static final String ACCEPT_CHANGES_TIP = "Accept the changes of the change set in all diagrams";
  static final String REJECT_CHANGES = "Reject";
  static final String REJECT_CHANGES_TIP = "Reject the changes of the change set in all diagrams";
  static final String MERGE_CHANGE_SETS_TIP = "Merge another change set into the chosen one: all its marks get the chosen change set";
  static final String REVIEW = "Review";
  static final String REVIEW_TIP = "Collapse the nodes of the model tree which have no changes below them, to review the changes";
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

  static String stereotypeTitle(String name) {
    return "Stereotype " + name;
  }

  /** @return why a name of a stereotype is refused, which has characters which the editors can not write */
  static String stereotypeNameInvalid(String name) {
    return "The stereotype name \"" + name + "\" may only have letters, digits and underscores.";
  }

  /** @return the warning that a label is shown by another stereotype too, which the user may want */
  static String stereotypeLabelShared(String label) {
    return "Another stereotype shows the label \"" + label + "\" too.";
  }

  /** @return why a name of a package of the profile is refused, which a package next to it has already */
  static String profilePackageNameTaken(String name) {
    return "A package named \"" + name + "\" exists already in this package.";
  }

  /** @return why a name of a stereotype is refused, which another one has already */
  static String stereotypeNameTaken(String name) {
    return "A stereotype named \"" + name + "\" exists already.";
  }

  static final String DELETION_INSIDE = "Inside";
  static final String DELETION_RELATIONS = "Relations";
  static final String DELETION_LINKS = "Association class links";
  static final String DELETION_PLACEMENTS = "Placements in diagrams";
  static final String DELETION_LIFELINES = "Lifelines which lose their type";
  static final String DELETION_DIAGRAM_LINKS = "Links to deleted diagrams";
  static final String STEREOTYPE_DELETION_ALSO = "The stereotype is taken away from:";
  static final String STEREOTYPE_DELETION_WITH_TAGGED_VALUES =
    "The stereotype is taken away from these, and the tagged values with keys of the stereotype go with it:";
  static final String DELETION_STEREOTYPE_TAGGED_VALUES = "Tagged values";
  static final String DELETION_STEREOTYPE_CLASSIFIERS = "Classifiers";

  /** @return the heading of the classes, interfaces or enums which lose a stereotype, all of one kind */
  static String classifiersOfKind(ClassKind_V001 kind) {
    return switch (kind) {
      case CLASS -> "Classes";
      case INTERFACE -> "Interfaces";
      case ENUM -> "Enums";
    };
  }

  static final String DELETION_STEREOTYPE_DIAGRAMS = "Elements in diagrams";
  static final String DELETION_PROFILE_PACKAGES = "Packages";
  static final String DELETION_PROFILE_STEREOTYPES = "Stereotypes";
  static final String DELETION_STEREOTYPE_SKETCH_ICONS = "Sketch icons";
  static final String STEREOTYPE_DELETION_ONLY_SKETCH_ICONS = "The stereotype is used by:";

  /** @param metaclass the name of the metaclass in UML, like Interface */
  static String appliesToQuestion(String stereotype, String metaclass) {
    return "Let the stereotype \"" + stereotype + "\" apply to " + metaclass + "?";
  }

  /** @param kind the word for what is deleted, like class */
  static String deletionQuestion(String kind, String name) {
    return "Delete " + kind + " \"" + name + "\"?";
  }

  /** @return the text of the small window which follows the mouse while several nodes of the model tree are dragged */
  static String draggedElements(int count) {
    return count + " elements";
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
