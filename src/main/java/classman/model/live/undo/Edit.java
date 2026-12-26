package classman.model.live.undo;

/** One step which the user can take back and do again. */
public interface Edit {
  void undo();

  void redo();
}
