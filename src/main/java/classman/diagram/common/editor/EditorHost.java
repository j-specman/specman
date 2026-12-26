package classman.diagram.common.editor;

import java.util.Locale;

/** What every diagram editor needs from the application it runs in, whatever the form of the diagram, and the way it
 * reports its work. The editor is modal, so nothing else changes the source while it is open. */
public interface EditorHost {
  /** Called after each completed operation, with the whole new source of the diagram. */
  void sourceChanged(String source);

  /** @return the current source of the diagram: after {@link #undo()} or {@link #redo()}, the editor reads it from
   * here. */
  String source();

  /** Takes back the last source reported by {@link #sourceChanged(String)}. The editor asks for this only as many
   * times as it has reported sources. */
  void undo();

  /** Restores the source which {@link #undo()} took back, as long as nothing was reported since. */
  void redo();

  /** @return the name of the change set whose marks the editor writes, null if the host doesn't track changes */
  String trackedChangeSet();

  /** @return the name of the change set the document is on, whether or not changes are tracked right now */
  String currentChangeSet();

  /** Switches the tracking of changes on or off for the whole document, not only for this editor. */
  void trackChanges(boolean enabled);

  /** Makes the change set with the name the one whose marks are written, for the whole document. */
  void chooseChangeSet(String name);

  /** @return the language of the editor's texts */
  Locale locale();
}
