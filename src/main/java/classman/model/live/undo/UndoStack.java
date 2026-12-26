package classman.model.live.undo;

import java.util.ArrayList;
import java.util.List;

/**
 * The history of a model: the edits which can be undone and redone. It records only while it is not paused. Undo and redo
 * pause it themselves, so what an edit does while it is taken back is not recorded again. {@link #compose(Runnable)}
 * makes everything which is recorded meanwhile one step. It is the part of the undo manager of Specman which has no
 * window attached.
 */
public class UndoStack {
  private final List<Edit> done = new ArrayList<>();
  private final List<Edit> undone = new ArrayList<>();
  private final List<List<Edit>> compositions = new ArrayList<>();
  private final List<Runnable> stateListeners = new ArrayList<>();
  private int pausedDepth;

  /** Notes an edit which has been done, unless the stack is paused. */
  public void record(Edit edit) {
    if (pausedDepth > 0) {
      return;
    }
    if (!compositions.isEmpty()) {
      compositions.get(compositions.size() - 1).add(edit);
      return;
    }
    done.add(edit);
    undone.clear();
    stateChanged();
  }

  /** Runs the work and makes the edits which it records one step. Nothing is recorded if it records nothing. */
  public void compose(Runnable work) {
    List<Edit> collected = new ArrayList<>();
    compositions.add(collected);
    try {
      work.run();
    }
    finally {
      compositions.remove(compositions.size() - 1);
      if (!collected.isEmpty()) {
        record(collected.size() == 1 ? collected.get(0) : new EditComposition(collected));
      }
    }
  }

  /** Runs the work without recording what it does. */
  public void runPaused(Runnable work) {
    pausedDepth++;
    try {
      work.run();
    }
    finally {
      pausedDepth--;
    }
  }

  public boolean canUndo() {
    return !done.isEmpty();
  }

  public boolean canRedo() {
    return !undone.isEmpty();
  }

  public void undo() {
    if (!canUndo()) {
      throw new IllegalStateException("Nothing to undo.");
    }
    Edit edit = done.remove(done.size() - 1);
    runPaused(edit::undo);
    undone.add(edit);
    stateChanged();
  }

  public void redo() {
    if (!canRedo()) {
      throw new IllegalStateException("Nothing to redo.");
    }
    Edit edit = undone.remove(undone.size() - 1);
    runPaused(edit::redo);
    done.add(edit);
    stateChanged();
  }

  /** Forgets all edits, for example after the model was loaded again from its file. */
  public void discardAll() {
    done.clear();
    undone.clear();
    stateChanged();
  }

  /** @param listener is run when what can be undone or redone has changed, to enable and disable the menu entries */
  public void addStateListener(Runnable listener) {
    stateListeners.add(listener);
  }

  private void stateChanged() {
    for (Runnable listener : new ArrayList<>(stateListeners)) {
      listener.run();
    }
  }
}
