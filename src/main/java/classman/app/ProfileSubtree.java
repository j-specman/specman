package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.List;

/** What lies in a package of the profile: the packages below it at any depth, and the stereotypes in it and in them. */
final class ProfileSubtree {
  private final ClassmanModel_LIMO model;
  private final ProfilePackage_LIMO root;

  ProfileSubtree(ClassmanModel_LIMO model, ProfilePackage_LIMO root) {
    this.model = model;
    this.root = root;
  }

  /** @return the packages inside of the package at any depth, every package before the ones inside of it */
  List<ProfilePackage_LIMO> packagesBelow() {
    List<ProfilePackage_LIMO> below = new ArrayList<>();
    collectBelow(root, below);
    return below;
  }

  /** @return the stereotypes in the package and in the packages below it, in the order of the model */
  List<Stereotype_LIMO> stereotypesInside() {
    List<ProfilePackage_LIMO> within = new ArrayList<>(packagesBelow());
    within.add(root);
    return model.stereotypes().stream().filter(stereotype -> within.contains(stereotype.profilePackage.get())).toList();
  }

  private void collectBelow(ProfilePackage_LIMO parent, List<ProfilePackage_LIMO> below) {
    for (ProfilePackage_LIMO each : model.profilePackages()) {
      if (each.parent.get() == parent) {
        below.add(each);
        collectBelow(each, below);
      }
    }
  }
}
