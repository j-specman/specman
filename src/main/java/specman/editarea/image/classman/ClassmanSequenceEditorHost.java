package specman.editarea.image.classman;

import classman.sequencediagram.editor.SequenceEditorHost;
import classman.sequencediagram.render.SequenceDiagramRenderer;

/** What the Classman sequence diagram editor gets from Specman: it reports its source to the edit area, which records
 * it as an undoable edit. */
public class ClassmanSequenceEditorHost extends ClassmanAreaHost implements SequenceEditorHost {

  public ClassmanSequenceEditorHost(ClassmanImageEditArea area) {
    super(area);
  }

  @Override
  public SequenceDiagramRenderer renderer() {
    return ClassmanRenderer.sequenceRenderer();
  }
}
