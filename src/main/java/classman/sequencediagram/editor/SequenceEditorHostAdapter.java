package classman.sequencediagram.editor;

import classman.common.editor.DelegatingEditorHost;
import classman.common.editor.EditorHost;
import classman.sequencediagram.render.SequenceDiagramRenderer;

/** The host of the sequence diagram editor: what every editor gets from the general host, plus the renderer. */
public final class SequenceEditorHostAdapter extends DelegatingEditorHost implements SequenceEditorHost {
  private final SequenceDiagramRenderer renderer;

  public SequenceEditorHostAdapter(EditorHost base, SequenceDiagramRenderer renderer) {
    super(base);
    this.renderer = renderer;
  }

  @Override
  public SequenceDiagramRenderer renderer() {
    return renderer;
  }
}
