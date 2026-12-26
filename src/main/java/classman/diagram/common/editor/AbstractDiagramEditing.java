package classman.diagram.common.editor;

/** What the editing of a diagram has in common, whatever its kind: it knows the current source, reports each operation
 * to the host, and counts its own undo steps. The host keeps the history: undo and redo are forwarded to it, but only
 * for the sources which this editing reported itself, so they never reach back to what happened before the editor was
 * opened.
 * @param <E> what the parser of the kind throws if a source has a syntax error */
public abstract class AbstractDiagramEditing<E extends Exception> {
  private final EditorHost host;
  private String source;
  private int undoableSteps;
  private int redoableSteps;

  protected AbstractDiagramEditing(EditorHost host) {
    this.host = host;
  }

  /** Reads the source into the model and resets everything which depends on it: the picture, the selection and what
   * is in progress. Doesn't report anything to the host. */
  protected abstract void load(String newSource) throws E;

  /** Loads the source the editing starts with. The subclass calls this from its constructor. */
  protected final void open(String newSource) throws E {
    load(newSource);
    source = newSource;
  }

  public String source() { return source; }

  public boolean canUndo() { return undoableSteps > 0; }

  public boolean canRedo() { return redoableSteps > 0; }

  /** Takes back the last operation, if there is one of this editing. */
  public void undo() {
    if (canUndo()) {
      host.undo();
      undoableSteps--;
      redoableSteps++;
      reloadFromHost();
    }
  }

  /** Does again the operation which was taken back last, if nothing was done since. */
  public void redo() {
    if (canRedo()) {
      host.redo();
      redoableSteps--;
      undoableSteps++;
      reloadFromHost();
    }
  }

  /** Takes over the source which an operation has written and reports it to the host. If it differs from the one
   * before, it is an undo step, and nothing can be redone any more. */
  protected final void report(String newSource) {
    if (!newSource.equals(source)) {
      undoableSteps++;
      redoableSteps = 0;
    }
    source = newSource;
    host.sourceChanged(source);
  }

  private void reloadFromHost() {
    try {
      open(host.source());
    }
    catch (RuntimeException e) {
      throw e;
    }
    catch (Exception e) {
      throw new IllegalStateException("The host holds a source which the editor wrote and can't read", e);
    }
  }
}
