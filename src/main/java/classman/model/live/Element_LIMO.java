package classman.model.live;

import classman.model.v001.shared.ChangeModel_V001;

/** Base of everything in the live model which has an ID: it knows its model and whether a change set added or removed it. */
public abstract class Element_LIMO {
  private final ClassmanModel_LIMO model;
  private final String id;
  /** Null if no change set added or removed the element. */
  public final ModelProperty<ChangeModel_V001> change;

  Element_LIMO(ClassmanModel_LIMO model, String id) {
    this.model = model;
    this.id = id;
    this.change = new ModelProperty<>(this, "change", null);
  }

  /** @return 8 lower-case hex characters, which never changes */
  public String id() {
    return id;
  }

  public ClassmanModel_LIMO model() {
    return model;
  }
}
