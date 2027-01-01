package classman.app;

import classman.ClassmanVersion;
import classman.model.v001.shared.ClassKind_V001;

/** The texts of the application window, read from the bundle {@code classman/app/classman} in the language of the
 * application, see {@link AppMessages}. They are in one place so that the code which uses them doesn't know the bundle. */
final class AppTexts {
  static final String PRODUCT = "Classman " + ClassmanVersion.getVersion();
  static final String UNTITLED = AppMessages.get("untitled");
  static final String NEW_MODEL_NAME = AppMessages.get("new.model.name");
  static final String PROFILE = AppMessages.get("profile");
  static final String GROUP_FILE = AppMessages.get("group.file");
  static final String GROUP_EDIT = AppMessages.get("group.edit");
  static final String GROUP_CHANGES = AppMessages.get("group.changes");
  static final String HELP = AppMessages.get("help");
  static final String SETTINGS = AppMessages.get("settings");
  static final String ABOUT = AppMessages.get("about");
  static final String MODEL_VERSION = AppMessages.get("model.version");
  static final String UNDO = AppMessages.get("undo");
  static final String REDO = AppMessages.get("redo");
  static final String NEW_PACKAGE = AppMessages.get("new.package");
  static final String NEW_ELEMENT = AppMessages.get("new.element");
  static final String NEW_DIAGRAM = AppMessages.get("new.diagram");
  static final String CLASS = AppMessages.get("class");
  static final String INTERFACE = AppMessages.get("interface");
  static final String ENUM = AppMessages.get("enum");
  static final String CLASS_DIAGRAM = AppMessages.get("class.diagram");
  static final String SEQUENCE_DIAGRAM = AppMessages.get("sequence.diagram");
  static final String SKETCH_DIAGRAM = AppMessages.get("sketch.diagram");
  static final String SHOW_IN_DIAGRAM = AppMessages.get("show.in.diagram");

  /** @return the entry which shows an element in the one diagram where it appears */
  static String showInDiagram(String diagramName) {
    return AppMessages.get("show.in.diagram.named", diagramName);
  }
  static final String NEW_STEREOTYPE = AppMessages.get("new.stereotype");
  static final String STEREOTYPE_PROPERTIES = AppMessages.get("stereotype.properties");
  static final String STEREOTYPE_NAME = AppMessages.get("stereotype.name");
  static final String STEREOTYPE_LABEL = AppMessages.get("stereotype.label");
  static final String STEREOTYPE_APPLIES_TO = AppMessages.get("stereotype.applies.to");
  static final String STEREOTYPE_TAG_KEYS = AppMessages.get("stereotype.tag.keys");
  static final String STEREOTYPE_NAME_EMPTY = AppMessages.get("stereotype.name.empty");
  static final String STEREOTYPE_LABEL_OR_ICON_MISSING = AppMessages.get("stereotype.label.or.icon.missing");
  static final String STEREOTYPE_ICON_REQUIRED = AppMessages.get("stereotype.icon.required");
  static final String STEREOTYPE_ICON = AppMessages.get("stereotype.icon");
  static final String STEREOTYPE_ICON_CHOOSE = AppMessages.get("stereotype.icon.choose");
  static final String STEREOTYPE_ICON_REMOVE = AppMessages.get("stereotype.icon.remove");
  static final String STEREOTYPE_NO_ICON = AppMessages.get("stereotype.no.icon");
  static final String STEREOTYPE_ICON_BROKEN = AppMessages.get("stereotype.icon.broken");
  static final String STEREOTYPE_ICON_CAN_NOT_BE_SHOWN = AppMessages.get("stereotype.icon.can.not.be.shown");
  static final String STEREOTYPE_ICON_NO_SVG = AppMessages.get("stereotype.icon.no.svg");
  static final String SVG_FILTER = AppMessages.get("svg.filter");

  static String iconUnusable(String fileName, String reason) {
    return AppMessages.get("icon.unusable", fileName, reason);
  }

  static String iconTooLarge(int kilobytes, int limitKilobytes) {
    return AppMessages.get("icon.too.large", kilobytes, limitKilobytes);
  }

  static final String TAG_KEY_ADD = AppMessages.get("tag.key.add");
  static final String TAG_KEY_REMOVE = AppMessages.get("tag.key.remove");
  static final String TAG_KEY_UP = AppMessages.get("tag.key.up");
  static final String TAG_KEY_DOWN = AppMessages.get("tag.key.down");

  static String tagKeyInvalid(String key) {
    return AppMessages.get("tag.key.invalid", key);
  }

  static String tagKeyTaken(String key) {
    return AppMessages.get("tag.key.taken", key);
  }
  static final String NAME_REFUSED = AppMessages.get("name.refused");
  static final String DELETE = AppMessages.get("delete");
  static final String CHANGE = AppMessages.get("change");
  static final String RENAME = AppMessages.get("rename");
  static final String OPEN_DIAGRAM = AppMessages.get("open.diagram");
  static final String COPY = AppMessages.get("copy");
  static final String PASTE = AppMessages.get("paste");

  static final String NEW_MODEL = AppMessages.get("new.model");
  static final String SAVE_AS = AppMessages.get("save.as");
  static final String SAVE_AS_TITLE = AppMessages.get("save.as.title");
  static final String UNSAVED_TITLE = AppMessages.get("unsaved.title");
  static final String DONT_SAVE = AppMessages.get("dont.save");
  static final String OVERWRITE_TITLE = AppMessages.get("overwrite.title");

  /** @param name the name of the model file, or of the model if it has none yet */
  static String unsavedQuestion(String name) {
    return AppMessages.get("unsaved.question", name);
  }

  static String overwriteQuestion(String file) {
    return AppMessages.get("overwrite.question", file);
  }

  static final String OPEN = AppMessages.get("open");
  static final String SAVE = AppMessages.get("save");
  static final String TRACK_CHANGES = AppMessages.get("track.changes");
  static final String TRACK_CHANGES_TIP = AppMessages.get("track.changes.tip");
  static final String CHANGE_SET = AppMessages.get("change.set");
  static final String AUTOSAVE_TIP = AppMessages.get("autosave.tip");
  static final String AUTOSAVE_OFF = AppMessages.get("autosave.off");
  static final String AUTOSAVE_5_SECONDS = AppMessages.get("autosave.5.seconds");
  static final String AUTOSAVE_1_MINUTE = AppMessages.get("autosave.1.minute");
  static final String AUTOSAVE_15_MINUTES = AppMessages.get("autosave.15.minutes");
  static final String AUTOLOAD_TIP = AppMessages.get("autoload.tip");
  static final String SETTINGS_LANGUAGE = AppMessages.get("settings.language");
  static final String SETTINGS_AUTOSAVE = AppMessages.get("settings.autosave");
  static final String SETTINGS_AUTOLOAD = AppMessages.get("settings.autoload");
  static final String SETTINGS_LANGUAGE_RESTART = AppMessages.get("settings.language.restart");
  static final String LANGUAGE_SYSTEM = AppMessages.get("language.system");
  static final String LANGUAGE_DE = AppMessages.get("language.de");
  static final String LANGUAGE_EN = AppMessages.get("language.en");
  static final String CHANGE_SET_TIP = AppMessages.get("change.set.tip");
  static final String ACCEPT_CHANGES = AppMessages.get("accept.changes");
  static final String ACCEPT_CHANGES_TIP = AppMessages.get("accept.changes.tip");
  static final String REJECT_CHANGES = AppMessages.get("reject.changes");
  static final String REJECT_CHANGES_TIP = AppMessages.get("reject.changes.tip");
  static final String MERGE_CHANGE_SETS_TIP = AppMessages.get("merge.change.sets.tip");
  static final String REVIEW = AppMessages.get("review");
  static final String REVIEW_TIP = AppMessages.get("review.tip");
  static final String DIAGRAM_AREA_HINT = AppMessages.get("diagram.area.hint");
  static final String CLOSE_DIAGRAM = AppMessages.get("close.diagram");
  static final String DETACH_DIAGRAM = AppMessages.get("detach.diagram");
  static final String DOCK_DIAGRAM = AppMessages.get("dock.diagram");
  static final String DIAGRAM_EMPTY = AppMessages.get("diagram.empty");
  static final String CLASS_DIAGRAM_ERROR = AppMessages.get("class.diagram.error");
  static final String SEQUENCE_DIAGRAM_ERROR = AppMessages.get("sequence.diagram.error");
  static final String SKETCH_DIAGRAM_ERROR = AppMessages.get("sketch.diagram.error");
  static final String FILE_FILTER = AppMessages.get("file.filter");
  static final String OPEN_FAILED = AppMessages.get("open.failed");
  static final String SAVE_FAILED = AppMessages.get("save.failed");
  static final String WORKING_COPY_FAILED = AppMessages.get("working.copy.failed");
  static final String RELOAD_FAILED = AppMessages.get("reload.failed");
  static final String WORKING_COPY_FOUND_TITLE = AppMessages.get("working.copy.found.title");
  /** @param name the name of the model file
   * @param fileTime the time of the file
   * @param workingCopyTime the time of the working copy */
  static String workingCopyFound(String name, String fileTime, String workingCopyTime) {
    return AppMessages.get("working.copy.found", name, fileTime, workingCopyTime);
  }
  static final String CANCEL = AppMessages.get("cancel");
  static final String OPEN_RECENT = AppMessages.get("open.recent");
  static final String EXIT = AppMessages.get("exit");
  static final String DELETION_ALSO = AppMessages.get("deletion.also");

  static String stereotypeTitle(String name) {
    return AppMessages.get("stereotype.title", name);
  }

  /** @return why a name of a stereotype is refused, which has characters which the editors can not write */
  static String stereotypeNameInvalid(String name) {
    return AppMessages.get("stereotype.name.invalid", name);
  }

  /** @return the warning that a label is shown by another stereotype too, which the user may want */
  static String stereotypeLabelShared(String label) {
    return AppMessages.get("stereotype.label.shared", label);
  }

  /** @return why a name of a package of the profile is refused, which a package next to it has already */
  static String profilePackageNameTaken(String name) {
    return AppMessages.get("profile.package.name.taken", name);
  }

  /** @return why a name of a stereotype is refused, which another one has already */
  static String stereotypeNameTaken(String name) {
    return AppMessages.get("stereotype.name.taken", name);
  }

  static final String KIND_CLASS = AppMessages.get("kind.class");
  static final String KIND_INTERFACE = AppMessages.get("kind.interface");
  static final String KIND_ENUM = AppMessages.get("kind.enum");
  static final String KIND_PACKAGE = AppMessages.get("kind.package");
  static final String KIND_DIAGRAM = AppMessages.get("kind.diagram");
  static final String KIND_RELATION = AppMessages.get("kind.relation");
  static final String KIND_ASSOCIATION_CLASS_LINK = AppMessages.get("kind.association.class.link");
  static final String KIND_STEREOTYPE = AppMessages.get("kind.stereotype");
  static final String DELETION_INSIDE = AppMessages.get("deletion.inside");
  static final String DELETION_RELATIONS = AppMessages.get("deletion.relations");
  static final String DELETION_LINKS = AppMessages.get("deletion.links");
  static final String DELETION_PLACEMENTS = AppMessages.get("deletion.placements");
  static final String DELETION_LIFELINES = AppMessages.get("deletion.lifelines");
  static final String DELETION_DIAGRAM_LINKS = AppMessages.get("deletion.diagram.links");
  static final String STEREOTYPE_DELETION_ALSO = AppMessages.get("stereotype.deletion.also");
  static final String STEREOTYPE_DELETION_WITH_TAGGED_VALUES = AppMessages.get("stereotype.deletion.with.tagged.values");
  static final String DELETION_STEREOTYPE_TAGGED_VALUES = AppMessages.get("deletion.stereotype.tagged.values");
  static final String DELETION_STEREOTYPE_CLASSIFIERS = AppMessages.get("deletion.stereotype.classifiers");

  /** @return the word for a kind of classifier, for a question like Delete class "Customer"? */
  static String kindOf(ClassKind_V001 kind) {
    return switch (kind) {
      case CLASS -> KIND_CLASS;
      case INTERFACE -> KIND_INTERFACE;
      case ENUM -> KIND_ENUM;
    };
  }

  /** @return the heading of the classes, interfaces or enums which lose a stereotype, all of one kind */
  static String classifiersOfKind(ClassKind_V001 kind) {
    return switch (kind) {
      case CLASS -> AppMessages.get("classifiers.classes");
      case INTERFACE -> AppMessages.get("classifiers.interfaces");
      case ENUM -> AppMessages.get("classifiers.enums");
    };
  }

  static final String DELETION_STEREOTYPE_DIAGRAMS = AppMessages.get("deletion.stereotype.diagrams");
  static final String DELETION_PROFILE_PACKAGES = AppMessages.get("deletion.profile.packages");
  static final String DELETION_PROFILE_STEREOTYPES = AppMessages.get("deletion.profile.stereotypes");
  static final String DELETION_STEREOTYPE_SKETCH_ICONS = AppMessages.get("deletion.stereotype.sketch.icons");
  static final String STEREOTYPE_DELETION_ONLY_SKETCH_ICONS = AppMessages.get("stereotype.deletion.only.sketch.icons");

  /** @param metaclass the name of the metaclass in UML, like Interface */
  static String appliesToQuestion(String stereotype, String metaclass) {
    return AppMessages.get("applies.to.question", stereotype, metaclass);
  }

  /** @param kind the word for what is deleted, like class */
  static String deletionQuestion(String kind, String name) {
    return AppMessages.get("deletion.question", kind, name);
  }

  /** @return the text of the small window which follows the mouse while several nodes of the model tree are dragged */
  static String draggedElements(int count) {
    return AppMessages.get("dragged.elements", count);
  }

  static String deletionQuestionMany(int count) {
    return AppMessages.get("deletion.question.many", count);
  }

  /** @return the heading of a group of what a deletion takes along, like Relations (2) */
  static String deletionHeading(String title, int count) {
    return title + " (" + count + ")";
  }

  static String deletionMore(int count) {
    return AppMessages.get("deletion.more", count);
  }

  private AppTexts() {
  }
}
