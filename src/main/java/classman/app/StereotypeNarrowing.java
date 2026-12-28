package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.Metaclass_V001;

/**
 * Changing what a stereotype applies to: The elements which have the stereotype and which the new metaclass doesn't cover
 * lose it, with the tagged values which belong to it, see {@link StereotypeUsers}, because the editor couldn't give it to
 * them and the sanitizer would refuse the file. The caller composes that with the change of the stereotype itself into one
 * step for undo.
 */
class StereotypeNarrowing {
  private final Stereotype_LIMO stereotype;
  private final Metaclass_V001 appliesTo;
  private final StereotypeUsers users;

  StereotypeNarrowing(ClassmanModel_LIMO model, Stereotype_LIMO stereotype, Metaclass_V001 appliesTo) {
    this.stereotype = stereotype;
    this.appliesTo = appliesTo;
    this.users = new StereotypeUsers(model, stereotype, metaclass -> !appliesTo.covers(metaclass));
  }

  /** @return what the user must be told before the change, null if nobody loses the stereotype by it */
  DeletionWarning warning() {
    return users.warning(AppTexts.appliesToQuestion(stereotype.name.get(), appliesTo.umlName), AppTexts.CHANGE);
  }

  /** Takes the stereotype away from the elements it no longer applies to. */
  void takeStereotypeAway() {
    users.takeStereotypeAway();
  }
}
