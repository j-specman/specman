package classman.model.live;

import classman.model.live.undo.Edit;

/** A stereotype which was taken out of the profile. */
class StereotypeRemovedEdit implements Edit {
  private final ClassmanModel_LIMO model;
  private final int index;
  private final Stereotype_LIMO stereotype;

  StereotypeRemovedEdit(ClassmanModel_LIMO model, int index, Stereotype_LIMO stereotype) {
    this.model = model;
    this.index = index;
    this.stereotype = stereotype;
  }

  @Override
  public void undo() {
    model.insertStereotypeInternal(index, stereotype);
  }

  @Override
  public void redo() {
    model.removeStereotypeInternal(stereotype);
  }
}
