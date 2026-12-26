package classman.diagram.classdiagram.editor;

import java.util.ArrayList;
import java.util.List;

/** A host with one history for everything which changes the diagram, whoever does it, like the stand-alone Classman. */
class GlobalHistoryHost extends RecordingEditorHost {
  private final List<String> history = new ArrayList<>();
  private int position;

  GlobalHistoryHost(String start) {
    history.add(start);
  }

  /** A step which didn't come from the editor, like a change in the tree. */
  void changeOutsideOfEditor(String source) {
    sourceChanged(source);
  }

  @Override
  public void sourceChanged(String source) {
    while (history.size() > position + 1) {
      history.remove(history.size() - 1);
    }
    history.add(source);
    position++;
  }

  @Override
  public String source() {
    return history.get(position);
  }

  @Override
  public boolean isUndoGlobal() {
    return true;
  }

  @Override
  public boolean canUndo() {
    return position > 0;
  }

  @Override
  public boolean canRedo() {
    return position < history.size() - 1;
  }

  @Override
  public void undo() {
    position--;
  }

  @Override
  public void redo() {
    position++;
  }
}
