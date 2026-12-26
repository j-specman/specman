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

  public boolean canUndo() { return host.isUndoGlobal() ? host.canUndo() : undoableSteps > 0; }

  public boolean canRedo() { return host.isUndoGlobal() ? host.canRedo() : redoableSteps > 0; }

  /** Takes back the last operation, if there is one of this editing, or the last step of the host if it keeps a history
   * of its own. */
  public void undo() {
    if (canUndo()) {
      host.undo();
      undoableSteps--;
      redoableSteps++;
      reloadAfterHistoryStep();
    }
  }

  /** Does again the operation which was taken back last, if nothing was done since. */
  public void redo() {
    if (canRedo()) {
      host.redo();
      redoableSteps--;
      undoableSteps++;
      reloadAfterHistoryStep();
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

  /** With a history of its own the host may have taken back something which is not in this diagram, so the source
   * is compared. */
  private void reloadAfterHistoryStep() {
    if (host.isUndoGlobal()) {
      refreshFromHost();
    }
    else {
      reload(host.source());
    }
  }

  /** Shows what the host holds now, after something outside of this editing has changed it. Nothing happens if it is
   * the source which the editing has already, so that what the editing reported itself doesn't reset the selection.
   * @return whether the source was another one, and the diagram was read again */
  public final boolean refreshFromHost() {
    String hostSource = host.source();
    if (hostSource.equals(source)) {
      return false;
    }
    reload(hostSource);
    return true;
  }

  /** Reads the source of the host and draws the diagram anew, even if the source is the one which the editing has. The
   * host calls this when something changes how the same source looks, like the colors of a stereotype. */
  public final void redrawFromHost() {
    reload(host.source());
  }

  private void reload(String hostSource) {
    try {
      open(hostSource);
    }
    catch (RuntimeException e) {
      throw e;
    }
    catch (Exception e) {
      throw new IllegalStateException("The host holds a source which the editor wrote and can't read", e);
    }
  }
}
