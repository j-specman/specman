package classman.diagram.common.profile;

import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.List;

/** The stereotypes of the profile of a model, as the diagram editors see them: by name, while the model knows them by
 * ID. If two have the same name, the first one counts. */
public class ProfileStereotypes implements StereotypeResolver {
  private ClassmanModel_LIMO model;

  public ProfileStereotypes(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** Looks at the profile of another model from now on, which has replaced the one before in the window. */
  public void useModel(ClassmanModel_LIMO newModel) {
    model = newModel;
  }

  public List<String> names() {
    return model.stereotypes().stream().map(stereotype -> stereotype.name.get()).distinct().toList();
  }

  /** @return the ID of the stereotype with the name, null if the profile has none */
  public String idOf(String name) {
    Stereotype_LIMO stereotype = withName(name);
    return stereotype == null ? null : stereotype.id();
  }

  /** @return the name of the stereotype with the ID, null if the profile has none */
  public String nameOf(String id) {
    return model.stereotypes().stream()
      .filter(stereotype -> stereotype.id().equals(id))
      .map(stereotype -> stereotype.name.get())
      .findFirst().orElse(null);
  }

  /** The label is the name if the stereotype has none of its own. There is no icon yet. */
  @Override
  public StereotypeLook lookOf(String name) {
    Stereotype_LIMO stereotype = withName(name);
    if (stereotype == null) {
      return null;
    }
    String label = stereotype.label.get() != null ? stereotype.label.get() : stereotype.name.get();
    return new StereotypeLook(label, null).withColors(stereotype.style.get().fill, stereotype.style.get().lineColor,
      stereotype.style.get().textColor);
  }

  private Stereotype_LIMO withName(String name) {
    return model.stereotypes().stream().filter(stereotype -> stereotype.name.get().equals(name)).findFirst()
      .orElse(null);
  }
}
