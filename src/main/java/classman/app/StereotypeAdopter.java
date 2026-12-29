package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.ProfilePackage_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.StereotypeModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

/** Makes stereotypes of a snippet part of the profile. A stereotype keeps its ID and its name unless the model has them
 * already: then it gets a new ID, and the name which {@link StereotypeCopyName} gives. So a paste into the same model makes
 * a counted copy, a paste into another model brings the stereotype as it is. The rest is taken over, the users of the
 * original are not copied. */
final class StereotypeAdopter {
  private final ClassmanModel_LIMO model;

  StereotypeAdopter(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** Creates the stereotypes in the package, or at the top level for null, as one step for undo.
   * @return the new stereotypes in the order of the snippet */
  List<Stereotype_LIMO> adopt(List<StereotypeModel_V001> copied, ProfilePackage_LIMO target) {
    List<Stereotype_LIMO> adopted = new ArrayList<>();
    model.compose(() -> {
      for (StereotypeModel_V001 original : copied) {
        adopted.add(adopt(original, target));
      }
    });
    return adopted;
  }

  private Stereotype_LIMO adopt(StereotypeModel_V001 original, ProfilePackage_LIMO target) {
    Stereotype_LIMO stereotype = model.createStereotype(idFor(original), nameFor(original));
    stereotype.profilePackage.set(target);
    stereotype.label.set(original.label);
    stereotype.icon.set(original.iconSvg);
    stereotype.appliesTo.set(original.appliesTo);
    stereotype.style.set(original.style.copy());
    stereotype.tagKeys.set(List.copyOf(original.tagKeys));
    return stereotype;
  }

  /** @return the ID of the original, which means the same stereotype if the model has none with it yet; a new one if the ID
   * is taken */
  private String idFor(StereotypeModel_V001 original) {
    return model.find(original.id) == null ? original.id : model.newId();
  }

  /** @return the name of the original if no stereotype has it, else a counted one */
  private String nameFor(StereotypeModel_V001 original) {
    Set<String> taken = namesOfProfile();
    return taken.contains(original.name) ? StereotypeCopyName.of(original.name, taken) : original.name;
  }

  private Set<String> namesOfProfile() {
    return model.stereotypes().stream().map(each -> each.name.get()).collect(Collectors.toSet());
  }
}
