package classman.sequencediagram.editor;

import classman.sequencediagram.render.SequenceDiagramRenderer;

import java.util.Locale;

/** What the sequence diagram editor needs from the application it runs in, and the way it reports its work. The
 * editor is modal, so nothing else changes the source while it is open. */
public interface SequenceEditorHost {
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

  /** @return the renderer which knows the colors of the host's change sets and the words of its language */
  SequenceDiagramRenderer renderer();

  /** @return the name of the change set whose marks the editor writes, null if the host doesn't track changes */
  String trackedChangeSet();

  /** @return the language of the editor's texts */
  Locale locale();
}
