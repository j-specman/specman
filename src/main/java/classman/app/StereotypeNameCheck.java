package classman.app;

import classman.app.tree.NameCheck;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.StereotypeReference_V001;

/** The name of a stereotype is how the editors and diagrams know it: they write it as {@code <<:Name>>}, which has room
 * for letters, digits and underscores only, and no two stereotypes of a profile have the same. */
class StereotypeNameCheck implements NameCheck {
  private final ClassmanModel_LIMO model;

  StereotypeNameCheck(ClassmanModel_LIMO model) {
    this.model = model;
  }

  @Override
  public boolean allowsTyping(Object edited, String text) {
    return StereotypeReference_V001.isValidName(text);
  }

  @Override
  public String problemOf(Object edited, String newName) {
    if (!StereotypeReference_V001.isValidName(newName)) {
      return AppTexts.stereotypeNameInvalid(newName);
    }
    for (Stereotype_LIMO other : model.stereotypes()) {
      if (other != edited && other.name.get().equals(newName)) {
        return AppTexts.stereotypeNameTaken(newName);
      }
    }
    return null;
  }
}
