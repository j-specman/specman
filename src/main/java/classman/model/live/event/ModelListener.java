package classman.model.live.event;

import java.util.List;

/** Wants to know what happens to the model. */
public interface ModelListener {
  /**
   * Gets all changes of one step: a single edit, or everything of a composed operation or of an undo or redo. A listener
   * must not change the model while it is told, the model refuses it. If it wants to react by changing something, it has
   * to do that later.
   */
  void modelChanged(List<ModelChange> changes);
}
