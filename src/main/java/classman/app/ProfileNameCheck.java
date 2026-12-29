package classman.app;

import classman.app.tree.NameCheck;
import classman.app.tree.PendingNode;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;

/** The names which the user types into the tree of the profile. A stereotype has the rules of {@link StereotypeNameCheck}.
 * A package has a name which only has to differ from the names of the other packages in the package it lies in: the
 * editors never show it, so it may have every character. */
class ProfileNameCheck implements NameCheck {
  private final ClassmanModel_LIMO model;
  private final StereotypeNameCheck stereotypes;

  ProfileNameCheck(ClassmanModel_LIMO model) {
    this.model = model;
    this.stereotypes = new StereotypeNameCheck(model);
  }

  @Override
  public boolean allowsTyping(Object edited, String text) {
    return isPackage(edited) || stereotypes.allowsTyping(edited, text);
  }

  @Override
  public String problemOf(Object edited, String newName) {
    if (!isPackage(edited)) {
      return stereotypes.problemOf(edited, newName);
    }
    ProfilePackage_LIMO parent = parentOf(edited);
    for (ProfilePackage_LIMO sibling : model.profilePackages()) {
      if (sibling != edited && sibling.parent.get() == parent && sibling.name.get().equals(newName)) {
        return AppTexts.profilePackageNameTaken(newName);
      }
    }
    return null;
  }

  private static boolean isPackage(Object edited) {
    return edited instanceof ProfilePackage_LIMO || edited instanceof PendingNode pending && pending.isProfilePackage();
  }

  /** @return the package which the package, or the place for a new one, is in, null for the top level */
  private static ProfilePackage_LIMO parentOf(Object edited) {
    return edited instanceof ProfilePackage_LIMO profilePackage ? profilePackage.parent.get()
      : (ProfilePackage_LIMO) ((PendingNode) edited).parent();
  }
}
