package classman.common.editor;

import java.util.Locale;

/** The base of the hosts a form of diagram makes from the general host: it passes on everything which every diagram
 * editor gets, so that the subclass adds only what its form needs. */
public abstract class DelegatingEditorHost implements EditorHost {
  private final EditorHost base;

  protected DelegatingEditorHost(EditorHost base) {
    this.base = base;
  }

  @Override
  public void sourceChanged(String source) {
    base.sourceChanged(source);
  }

  @Override
  public String source() {
    return base.source();
  }

  @Override
  public void undo() {
    base.undo();
  }

  @Override
  public void redo() {
    base.redo();
  }

  @Override
  public String trackedChangeSet() {
    return base.trackedChangeSet();
  }

  @Override
  public Locale locale() {
    return base.locale();
  }
}
