package classman.model.live.event;

import classman.model.live.Element_LIMO;
import classman.model.live.ModelProperty;
import classman.model.live.Package_LIMO;

/**
 * One change of the model, as the listeners get it. A move of an element is a removal and an insertion in the same
 * bundle. For an insertion or removal the index says where in the parent the element is or was.
 */
public class ModelChange {
  private final ModelChangeType type;
  private final Element_LIMO element;
  private final ModelProperty<?> property;
  private final Package_LIMO parent;
  private final int index;

  private ModelChange(ModelChangeType type, Element_LIMO element, ModelProperty<?> property, Package_LIMO parent,
                      int index) {
    this.type = type;
    this.element = element;
    this.property = property;
    this.parent = parent;
    this.index = index;
  }

  public static ModelChange changed(ModelProperty<?> property) {
    return new ModelChange(ModelChangeType.CHANGED, property.owner(), property, null, -1);
  }

  /** @param parent null for a stereotype, which lies in the profile */
  public static ModelChange added(Element_LIMO element, Package_LIMO parent, int index) {
    return new ModelChange(ModelChangeType.ADDED, element, null, parent, index);
  }

  /** @param parent null for a stereotype, which lay in the profile */
  public static ModelChange removed(Element_LIMO element, Package_LIMO parent, int index) {
    return new ModelChange(ModelChangeType.REMOVED, element, null, parent, index);
  }

  public ModelChangeType type() {
    return type;
  }

  /** @return the element which changed, was inserted or was removed */
  public Element_LIMO element() {
    return element;
  }

  /** @return the property which has another value, null unless the type is CHANGED */
  public ModelProperty<?> property() {
    return property;
  }

  /** @return the package which the element was inserted into or removed from, null for a stereotype or a change */
  public Package_LIMO parent() {
    return parent;
  }

  /** @return the place of the element in its parent after the insertion or before the removal, -1 for a change */
  public int index() {
    return index;
  }
}
