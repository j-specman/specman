package classman.model.live;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** A stereotype of the profile, which classes can get assigned. */
public class Stereotype_LIMO extends AbstractElement_LIMO {
  public final ModelProperty<String> name;
  /** The package of the profile which the stereotype lies in, null for the top level. */
  public final ModelProperty<ProfilePackage_LIMO> profilePackage;
  /** Null if the stereotype has no label, so that it shows only its icon. One of label and icon is there. */
  public final ModelProperty<String> label;
  /** The markup of the SVG which stands for the stereotype, null if it has no icon. */
  public final ModelProperty<String> icon;
  /** The metaclass the stereotype applies to, Element for all. Never null. */
  public final ModelProperty<Metaclass_V001> appliesTo;
  /** The look of the stereotype. The style is not changed, a new one is set instead. */
  public final ModelProperty<ElementStyleModel_V001> style;
  /** The keys of the tagged values which a class with this stereotype can have. The list is not changed, a new one is set. */
  public final ModelProperty<List<String>> tagKeys;

  Stereotype_LIMO(ClassmanModel_LIMO model, String id, String name) {
    super(model, id);
    this.name = new ModelProperty<>(this, "name", name);
    this.profilePackage = new ModelProperty<>(this, "profilePackage", null);
    this.label = new ModelProperty<>(this, "label", null);
    this.icon = new ModelProperty<>(this, "icon", null);
    this.appliesTo = new ModelProperty<>(this, "appliesTo", Metaclass_V001.ELEMENT);
    this.style = new ModelProperty<>(this, "style", new ElementStyleModel_V001());
    this.tagKeys = new ModelProperty<>(this, "tagKeys", List.of());
  }
}
