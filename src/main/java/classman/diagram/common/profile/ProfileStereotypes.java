package classman.diagram.common.profile;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.StereotypeModel_V001;

import java.util.List;

/** The profile of a live model, which changes while the user edits it. */
public class ProfileStereotypes extends StereotypeProfile {
  private ClassmanModel_LIMO model;

  public ProfileStereotypes(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** Looks at the profile of another model from now on, which has replaced the one before in the window. */
  public void useModel(ClassmanModel_LIMO newModel) {
    model = newModel;
  }

  @Override
  protected List<StereotypeModel_V001> entries() {
    return model.stereotypes().stream().map(ProfileStereotypes::entryOf).toList();
  }

  private static StereotypeModel_V001 entryOf(Stereotype_LIMO stereotype) {
    StereotypeModel_V001 entry = new StereotypeModel_V001(stereotype.name.get(), stereotype.id());
    entry.label = stereotype.label.get();
    entry.iconSvg = stereotype.icon.get();
    entry.appliesTo = stereotype.appliesTo.get();
    entry.tagKeys.addAll(stereotype.tagKeys.get());
    entry.style = stereotype.style.get();
    return entry;
  }
}
