package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;

/**
 * Deleting a stereotype of the profile: It is taken away from every class, and from every lifeline and fragment of the
 * sequence diagrams which has it, with the tagged values which belong to it, see {@link StereotypeUsers}, so that no
 * diagram keeps an ID which leads nowhere. All of it is one step for undo.
 */
class StereotypeDeletion {
  private final ClassmanModel_LIMO model;
  private final Stereotype_LIMO stereotype;
  private final StereotypeUsers users;

  StereotypeDeletion(ClassmanModel_LIMO model, Stereotype_LIMO stereotype) {
    this.model = model;
    this.stereotype = stereotype;
    this.users = new StereotypeUsers(model, stereotype, metaclass -> true);
  }

  /** @return what the user must be told before it is deleted, null if nobody has the stereotype */
  DeletionWarning warning() {
    return users.warning(AppTexts.deletionQuestion("stereotype", stereotype.name.get()), AppTexts.DELETE);
  }

  void perform() {
    model.compose(() -> {
      users.takeStereotypeAway();
      model.removeStereotype(stereotype);
    });
  }
}
