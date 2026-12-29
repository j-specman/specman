package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.ClassmanModel_V001;
import classman.model.v001.ProfilePackageModel_V001;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * Makes the packages and stereotypes of a snippet part of the profile. Each keeps its ID and its name unless the model has
 * them already: then it gets a new ID, and the name which {@link CopyName} gives. So a paste into the same model makes a
 * counted copy, a paste into another model brings the elements as they are. Inside of the snippet the packages keep their
 * structure, what lies in no package of the snippet goes into the target. The rest is taken over, the users of the
 * stereotypes are not copied. An adopter is used once.
 */
final class ProfileAdopter {
  private final ClassmanModel_LIMO model;
  private final ClassmanModel_V001 snippet;
  private final ProfilePackage_LIMO target;
  private final Map<String, ProfilePackageModel_V001> snippetPackagesById = new HashMap<>();
  private final Map<String, ProfilePackage_LIMO> adoptedPackages = new HashMap<>();
  private final Set<String> underConstruction = new HashSet<>();
  private final List<AbstractElement_LIMO> adoptedAtTarget = new ArrayList<>();

  /** @param target the package which what the snippet has at its top goes into, null for the top level of the profile */
  ProfileAdopter(ClassmanModel_LIMO model, ClassmanModel_V001 snippet, ProfilePackage_LIMO target) {
    this.model = model;
    this.snippet = snippet;
    this.target = target;
  }

  /** Creates the packages and stereotypes as one step for undo.
   * @return the new elements which lie in the target, packages first */
  List<AbstractElement_LIMO> adopt() {
    for (ProfilePackageModel_V001 profilePackage : snippet.profilePackages) {
      snippetPackagesById.put(profilePackage.id, profilePackage);
    }
    model.compose(() -> {
      for (ProfilePackageModel_V001 profilePackage : snippet.profilePackages) {
        adoptPackage(profilePackage);
      }
      for (StereotypeModel_V001 stereotype : snippet.stereotypes) {
        adoptStereotype(stereotype);
      }
    });
    return adoptedAtTarget;
  }

  /** @return the new package, null if it is under construction, which a snippet which says that packages lie in each other
   * leads to */
  private ProfilePackage_LIMO adoptPackage(ProfilePackageModel_V001 original) {
    if (adoptedPackages.containsKey(original.id)) {
      return adoptedPackages.get(original.id);
    }
    if (!underConstruction.add(original.id)) {
      return null;
    }
    ProfilePackage_LIMO parent = parentFor(original.parentId);
    ProfilePackage_LIMO adopted = model.createProfilePackage(parent, idFor(original.id), nameFor(parent, original.name));
    adoptedPackages.put(original.id, adopted);
    if (!snippetPackagesById.containsKey(original.parentId)) {
      adoptedAtTarget.add(adopted);
    }
    return adopted;
  }

  private void adoptStereotype(StereotypeModel_V001 original) {
    if (!StereotypeReference_V001.isValidName(original.name)) {
      return;
    }
    Stereotype_LIMO stereotype = model.createStereotype(idFor(original.id), nameFor(original.name));
    stereotype.profilePackage.set(parentFor(original.parentId));
    stereotype.label.set(original.label);
    stereotype.icon.set(original.iconSvg);
    stereotype.appliesTo.set(original.appliesTo);
    stereotype.style.set(original.style.copy());
    stereotype.tagKeys.set(List.copyOf(original.tagKeys));
    if (!snippetPackagesById.containsKey(original.parentId)) {
      adoptedAtTarget.add(stereotype);
    }
  }

  /** @return the new package which the snippet says something lies in, the target if the snippet says none of its own */
  private ProfilePackage_LIMO parentFor(String parentId) {
    ProfilePackageModel_V001 parentInSnippet = snippetPackagesById.get(parentId);
    ProfilePackage_LIMO parent = parentInSnippet == null ? null : adoptPackage(parentInSnippet);
    return parent == null ? target : parent;
  }

  /** @return the ID of the original, which means the same element if the model has none with it yet; a new one if the ID
   * is taken */
  private String idFor(String originalId) {
    return model.find(originalId) == null ? originalId : model.newId();
  }

  /** @return the name of the stereotype if no stereotype has it, else a counted one */
  private String nameFor(String originalName) {
    Set<String> taken = model.stereotypes().stream().map(each -> each.name.get()).collect(Collectors.toSet());
    return CopyName.of(originalName, taken);
  }

  /** @return the name of the package if no package next to it in the parent has it, else a counted one */
  private String nameFor(ProfilePackage_LIMO parent, String originalName) {
    Set<String> taken = model.profilePackages().stream().filter(each -> each.parent.get() == parent)
      .map(each -> each.name.get()).collect(Collectors.toSet());
    return CopyName.of(originalName, taken);
  }
}
