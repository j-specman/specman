package classman.model.live;

import classman.model.live.undo.Edit;

/** The change of a property from one value to another. */
class PropertyEdit<T> implements Edit {
  private final ModelProperty<T> property;
  private final T oldValue;
  private final T newValue;

  PropertyEdit(ModelProperty<T> property, T oldValue, T newValue) {
    this.property = property;
    this.oldValue = oldValue;
    this.newValue = newValue;
  }

  @Override
  public void undo() {
    property.restore(oldValue);
  }

  @Override
  public void redo() {
    property.restore(newValue);
  }
}
