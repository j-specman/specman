package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * Deleting a package of the profile: everything inside goes with it, the packages below it and all the stereotypes in it
 * and in them, each as when it is deleted on its own, see {@link StereotypeDeletion}. The user is told once what goes: the
 * packages and stereotypes, and who has the stereotypes. All of it is one step for undo.
 */
class ProfilePackageDeletion {
  private final ClassmanModel_LIMO model;
  private final ProfilePackage_LIMO profilePackage;

  ProfilePackageDeletion(ClassmanModel_LIMO model, ProfilePackage_LIMO profilePackage) {
    this.model = model;
    this.profilePackage = profilePackage;
  }

  /** @return what the user must be told before it is deleted, null if the package is empty */
  DeletionWarning warning() {
    List<ProfilePackage_LIMO> packages = packagesBelow();
    List<Stereotype_LIMO> stereotypes = stereotypesInside();
    if (packages.isEmpty() && stereotypes.isEmpty()) {
      return null;
    }
    List<DeletionWarningGroup> groups = new ArrayList<>();
    addGroup(groups, AppTexts.DELETION_PROFILE_PACKAGES, packages.stream().map(each -> each.name.get()).toList());
    addGroup(groups, AppTexts.DELETION_PROFILE_STEREOTYPES, stereotypes.stream().map(each -> each.name.get()).toList());
    groups.addAll(groupsOfUsers(stereotypes));
    return new DeletionWarning(AppTexts.deletionQuestion("package", profilePackage.name.get()), groups);
  }

  /** Takes the stereotypes away from their users, then the stereotypes, then the packages from the inside out. */
  void perform() {
    List<ProfilePackage_LIMO> packages = packagesBelow();
    model.compose(() -> {
      for (Stereotype_LIMO stereotype : stereotypesInside()) {
        new StereotypeDeletion(model, stereotype).perform();
      }
      for (int index = packages.size() - 1; index >= 0; index--) {
        model.removeProfilePackage(packages.get(index));
      }
      model.removeProfilePackage(profilePackage);
    });
  }

  /** @return who has the stereotypes, one group for each kind of user, a line for each with the name of the stereotype in
   * front, in the order of the stereotypes */
  private List<DeletionWarningGroup> groupsOfUsers(List<Stereotype_LIMO> stereotypes) {
    Map<String, List<String>> linesByTitle = new LinkedHashMap<>();
    for (Stereotype_LIMO stereotype : stereotypes) {
      DeletionWarning own = new StereotypeDeletion(model, stereotype).warning();
      if (own == null) {
        continue;
      }
      for (DeletionWarningGroup group : own.groups()) {
        List<String> lines = linesByTitle.computeIfAbsent(group.title(), title -> new ArrayList<>());
        for (String line : group.lines()) {
          lines.add(stereotype.name.get() + ": " + line);
        }
      }
    }
    List<DeletionWarningGroup> groups = new ArrayList<>();
    linesByTitle.forEach((title, lines) -> groups.add(new DeletionWarningGroup(title, lines)));
    return groups;
  }

  private static void addGroup(List<DeletionWarningGroup> groups, String title, List<String> lines) {
    if (!lines.isEmpty()) {
      groups.add(new DeletionWarningGroup(title, lines));
    }
  }

  /** @return the packages inside of the package at any depth, every package before the ones inside of it */
  private List<ProfilePackage_LIMO> packagesBelow() {
    List<ProfilePackage_LIMO> below = new ArrayList<>();
    collectBelow(profilePackage, below);
    return below;
  }

  private void collectBelow(ProfilePackage_LIMO parent, List<ProfilePackage_LIMO> below) {
    for (ProfilePackage_LIMO each : model.profilePackages()) {
      if (each.parent.get() == parent) {
        below.add(each);
        collectBelow(each, below);
      }
    }
  }

  /** @return the stereotypes in the package and in the packages below it, in the order of the model */
  private List<Stereotype_LIMO> stereotypesInside() {
    List<ProfilePackage_LIMO> within = new ArrayList<>(packagesBelow());
    within.add(profilePackage);
    return model.stereotypes().stream().filter(stereotype -> within.contains(stereotype.profilePackage.get())).toList();
  }
}
