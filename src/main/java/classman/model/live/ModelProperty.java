package classman.model.live;

import classman.model.live.event.ModelChange;

import java.util.Objects;

/**
 * A value of an element which the user can change, and take back. Setting a value which is no other than the one it
 * has does nothing: no change is told and no edit is recorded, so the history isn't filled with entries for values which
 * a resynchronization has set again.
 */
public class ModelProperty<T> {
  private final AbstractElement_LIMO owner;
  private final String name;
  private T value;

  ModelProperty(AbstractElement_LIMO owner, String name, T initialValue) {
    this.owner = owner;
    this.name = name;
    this.value = initialValue;
  }

  public T get() {
    return value;
  }

  public String name() {
    return name;
  }

  public AbstractElement_LIMO owner() {
    return owner;
  }

  /** Gives the property a value, records the edit and tells the listeners. */
  public void set(T newValue) {
    if (Objects.equals(value, newValue)) {
      return;
    }
    owner.model().assertNotDelivering();
    T oldValue = value;
    value = newValue;
    owner.model().record(new PropertyEdit<>(this, oldValue, newValue));
    owner.model().fire(ModelChange.changed(this));
  }

  /** For the edits: gives the value back which the property had, and tells the listeners. */
  void restore(T restoredValue) {
    value = restoredValue;
    owner.model().fire(ModelChange.changed(this));
  }
}
