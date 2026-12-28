package classman.diagram.common.profile;

import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.VectorImageCache;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** The stereotypes of the profile of a model, as the diagram editors and the renderer see them: by name, while the model
 * knows them by ID. If two have the same name, the first one counts. Where the entries come from is up to the
 * subclass. */
public abstract class StereotypeProfile implements StereotypeResolver {
  private final VectorImageCache icons = new VectorImageCache();

  /** @return the stereotypes of the profile in the order of the profile; only name, ID, label and style count here */
  protected abstract List<StereotypeModel_V001> entries();

  public List<String> names() {
    return entries().stream().map(stereotype -> stereotype.name).distinct().toList();
  }

  /** @return the names of the stereotypes which apply to elements of the metaclass, in the order of the profile */
  public List<String> namesApplyingTo(Metaclass_V001 metaclass) {
    return entries().stream().filter(stereotype -> stereotype.appliesTo.covers(metaclass)).map(stereotype -> stereotype.name)
      .distinct().toList();
  }

  /** @return the ID of the stereotype with the name, null if the profile has none */
  public String idOf(String name) {
    StereotypeModel_V001 stereotype = withName(name);
    return stereotype == null ? null : stereotype.id;
  }

  /** @return the name of the stereotype with the ID, null if the profile has none */
  public String nameOf(String id) {
    return entries().stream()
      .filter(stereotype -> stereotype.id.equals(id))
      .map(stereotype -> stereotype.name)
      .findFirst().orElse(null);
  }

/** @return the keys of the tagged values which the stereotype suggests, in their order, none if the profile has no   * stereotype of the name */  public List<String> tagKeysOf(String name) {    StereotypeModel_V001 stereotype = withName(name);    return stereotype == null ? List.of() : List.copyOf(stereotype.tagKeys);  }
  /** The label is empty if the stereotype has none, which then shows only its icon. The icon is the SVG of the
   * stereotype, none if it has none or the SVG can not be shown. */
  @Override
  public StereotypeLook lookOf(String name) {
    StereotypeModel_V001 stereotype = withName(name);
    if (stereotype == null) {
      return null;
    }
    String label = stereotype.label != null ? stereotype.label : "";
    return new StereotypeLook(label, icons.of(stereotype.iconSvg)).withColors(stereotype.style.fill, stereotype.style.lineColor,
      stereotype.style.textColor);
  }

  private StereotypeModel_V001 withName(String name) {
    return entries().stream().filter(stereotype -> stereotype.name.equals(name)).findFirst().orElse(null);
  }
}
