package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.List;

/**
 * Deleting a stereotype of the profile: It is taken away from every class, and from every lifeline and fragment of the
 * sequence diagrams which has it, with the tagged values which belong to it, see {@link StereotypeUsers}, so that no
 * diagram keeps an ID which leads nowhere. The icons of the sketch diagrams stay and only lose the ID, see
 * {@link StereotypeSketchIcons}. All of it is one step for undo.
 */
class StereotypeDeletion {
  private final ClassmanModel_LIMO model;
  private final Stereotype_LIMO stereotype;
  private final StereotypeUsers users;
  private final StereotypeSketchIcons sketchIcons;

  StereotypeDeletion(ClassmanModel_LIMO model, Stereotype_LIMO stereotype) {
    this.model = model;
    this.stereotype = stereotype;
    this.users = new StereotypeUsers(model, stereotype, metaclass -> true);
    this.sketchIcons = new StereotypeSketchIcons(model, stereotype);
  }

  /** @return what the user must be told before it is deleted, null if nobody has the stereotype */
  DeletionWarning warning() {
    DeletionWarning ofUsers = users.warning(AppTexts.deletionQuestion(AppTexts.KIND_STEREOTYPE, stereotype.name.get()), AppTexts.DELETE);
    List<String> icons = sketchIcons.diagramsDescribed();
    if (icons.isEmpty()) {
      return ofUsers;
    }
    DeletionWarningGroup iconGroup = new DeletionWarningGroup(AppTexts.DELETION_STEREOTYPE_SKETCH_ICONS, icons);
    if (ofUsers == null) {
      return new DeletionWarning(AppTexts.deletionQuestion(AppTexts.KIND_STEREOTYPE, stereotype.name.get()),
        AppTexts.STEREOTYPE_DELETION_ONLY_SKETCH_ICONS, List.of(iconGroup), AppTexts.DELETE);
    }
    List<DeletionWarningGroup> groups = new ArrayList<>(ofUsers.groups());
    groups.add(iconGroup);
    return new DeletionWarning(ofUsers.question(), ofUsers.lead(), groups, ofUsers.confirmLabel());
  }

  void perform() {
    model.compose(() -> {
      users.takeStereotypeAway();
      sketchIcons.dropId();
      model.removeStereotype(stereotype);
    });
  }
}
