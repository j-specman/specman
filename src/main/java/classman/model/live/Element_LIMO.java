package classman.model.live;

import classman.model.v001.shared.ChangeModel_V001;

import java.util.List;

/**
 * Base of everything in the live model which has an ID: it knows its model, the element which contains it, and whether a
 * change set added or removed it.
 */
public abstract class Element_LIMO {
  private final ClassmanModel_LIMO model;
  private final String id;
  private Element_LIMO container;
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

  /** @return the package which the node lies in, or the class which the member belongs to, null for the elements which
   * belong to the model itself and for an element which has been taken out of the model */
  public Element_LIMO container() {
    return container;
  }

  void setContainer(Element_LIMO container) {
    this.container = container;
  }

  /** @return the element and everything which lies below it, the element first */
  List<Element_LIMO> selfAndDescendants() {
    return List.of(this);
  }
}
