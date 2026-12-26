package classman.model.live;

import classman.model.live.undo.Edit;

/** A stereotype which was added to the profile. */
class StereotypeInsertedEdit implements Edit {
  private final ClassmanModel_LIMO model;
  private final int index;
  private final Stereotype_LIMO stereotype;

  StereotypeInsertedEdit(ClassmanModel_LIMO model, int index, Stereotype_LIMO stereotype) {
    this.model = model;
    this.index = index;
    this.stereotype = stereotype;
  }

  @Override
  public void undo() {
    model.removeStereotypeInternal(stereotype);
  }

  @Override
  public void redo() {
    model.insertStereotypeInternal(index, stereotype);
  }
}
