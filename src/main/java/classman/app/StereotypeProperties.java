package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.ElementStyleModel_V001;

import java.util.List;
import java.util.Objects;

/** What the user can change of a stereotype in its dialog: the name, the label, the colors and the tag keys. */
final class StereotypeProperties {
  final String name;
  /** Null if the stereotype shows its name. */
  final String label;
  /** The markup of the SVG of the icon, null if the stereotype has none. */
  final String iconSvg;
  /** The colors, and what else the style of the stereotype has, which the dialog leaves as it is. */
  final ElementStyleModel_V001 style;
  final List<String> tagKeys;

  StereotypeProperties(String name, String label, String iconSvg, ElementStyleModel_V001 style, List<String> tagKeys) {
    this.name = name;
    this.label = label;
    this.iconSvg = iconSvg;
    this.style = style.copy();
    this.tagKeys = List.copyOf(tagKeys);
  }

  static StereotypeProperties of(Stereotype_LIMO stereotype) {
    return new StereotypeProperties(stereotype.name.get(), stereotype.label.get(), stereotype.icon.get(), stereotype.style.get(),
      stereotype.tagKeys.get());
  }

  /** Gives the stereotype what the properties say, as one step for undo. Nothing is changed, and nothing is left to undo,
   * if they are the ones which it has. */
  void applyTo(ClassmanModel_LIMO model, Stereotype_LIMO stereotype) {
    if (equals(of(stereotype))) {
      return;
    }
    model.compose(() -> {
      stereotype.name.set(name);
      stereotype.label.set(label);
      stereotype.icon.set(iconSvg);
      stereotype.style.set(style.copy());
      stereotype.tagKeys.set(tagKeys);
    });
  }

  @Override
  public boolean equals(Object other) {
    return other instanceof StereotypeProperties properties && name.equals(properties.name)
      && Objects.equals(label, properties.label) && Objects.equals(iconSvg, properties.iconSvg)
      && style.equals(properties.style) && tagKeys.equals(properties.tagKeys);
  }

  @Override
  public int hashCode() {
    return Objects.hash(name, label, iconSvg, style, tagKeys);
  }
}
