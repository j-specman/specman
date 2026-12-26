package classman.model.live.undo;

import java.util.ArrayList;
import java.util.List;

/** Several edits which are undone and redone as one step. Undo goes backwards, redo forwards. */
class EditComposition implements Edit {
  private final List<Edit> edits;

  EditComposition(List<Edit> edits) {
    this.edits = new ArrayList<>(edits);
  }

  @Override
  public void undo() {
    for (int i = edits.size() - 1; i >= 0; i--) {
      edits.get(i).undo();
    }
  }

  @Override
  public void redo() {
    for (Edit edit : edits) {
      edit.redo();
    }
  }
}
