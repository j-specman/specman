package classman.model.live;

/** A stereotype of the profile, which classes can get assigned. */
public class Stereotype_LIMO extends Element_LIMO {
  public final ModelProperty<String> name;
  /** Null if the stereotype has no label of its own. */
  public final ModelProperty<String> label;

  Stereotype_LIMO(ClassmanModel_LIMO model, String id, String name) {
    super(model, id);
    this.name = new ModelProperty<>(this, "name", name);
    this.label = new ModelProperty<>(this, "label", null);
  }
}
