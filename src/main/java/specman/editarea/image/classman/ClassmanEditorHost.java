package specman.editarea.image.classman;

import classman.editor.EditorHost;
import classman.render.DiagramRenderer;
import specman.ChangeSet;
import specman.metatag.generic.config.MetaTagConfig;

import java.util.List;

import static specman.ChangeSet.changeset;
import static specman.Specman.editor;

/** What the Classman class diagram editor gets from Specman: it reports its source to the edit area, which records it
 * as an undoable edit, and writes change marks if Specman tracks changes. */
public class ClassmanEditorHost extends ClassmanAreaHost implements EditorHost {

  public ClassmanEditorHost(ClassmanImageEditArea area) {
    super(area);
  }

  @Override
  public DiagramRenderer renderer() {
    return ClassmanRenderer.renderer();
  }

  @Override
  public String trackedChangeSet() {
    return editor().aenderungenVerfolgen() ? changeset().name : null;
  }

  @Override
  public List<String> changeSets() {
    return List.copyOf(ChangeSet.ALL.keySet());
  }

  @Override
  public List<String> stereotypeConfigs() {
    return editor().metaTagConfigs().stream().map(MetaTagConfig::getName).toList();
  }
}
