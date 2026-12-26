package classman.model.live.event;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.ModelProperty;

/**
 * One change of the model, as the listeners get it. A move of an element is a removal and an insertion in the same
 * bundle. For an insertion or removal the index says where in the parent the element is or was.
 */
public class ModelChange {
  private final ModelChangeType type;
  private final AbstractElement_LIMO element;
  private final ModelProperty<?> property;
  private final AbstractElement_LIMO parent;
  private final int index;

  private ModelChange(ModelChangeType type, AbstractElement_LIMO element, ModelProperty<?> property, AbstractElement_LIMO parent,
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

  /** @param parent the package or class which the element was inserted into, null for an element of the model itself:
   * a stereotype, a relation or a link */
  public static ModelChange added(AbstractElement_LIMO element, AbstractElement_LIMO parent, int index) {
    return new ModelChange(ModelChangeType.ADDED, element, null, parent, index);
  }

  /** @param parent the package or class which the element was taken out of, null for an element of the model itself */
  public static ModelChange removed(AbstractElement_LIMO element, AbstractElement_LIMO parent, int index) {
    return new ModelChange(ModelChangeType.REMOVED, element, null, parent, index);
  }

  public ModelChangeType type() {
    return type;
  }

  /** @return the element which changed, was inserted or was removed */
  public AbstractElement_LIMO element() {
    return element;
  }

  /** @return the property which has another value, null unless the type is CHANGED */
  public ModelProperty<?> property() {
    return property;
  }

  /** @return the package or class which the element was inserted into or removed from, null for an element of the model
   * itself (stereotype, relation, link) and for a change */
  public AbstractElement_LIMO parent() {
    return parent;
  }

  /** @return the place of the element in its parent after the insertion or before the removal, -1 for a change */
  public int index() {
    return index;
  }
}
