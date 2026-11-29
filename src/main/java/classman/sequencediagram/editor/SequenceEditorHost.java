package classman.sequencediagram.editor;

import classman.common.editor.EditorHost;
import classman.sequencediagram.render.SequenceDiagramRenderer;

/** What the sequence diagram editor needs from the application it runs in, on top of what every diagram editor needs. */
public interface SequenceEditorHost extends EditorHost {
  /** @return the renderer which knows the colors of the host's change sets and the words of its language */
  SequenceDiagramRenderer renderer();
}
