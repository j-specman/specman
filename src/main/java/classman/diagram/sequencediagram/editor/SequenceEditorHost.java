package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.EditorHost;
import classman.diagram.sequencediagram.render.SequenceDiagramRenderer;

import java.util.List;

/** What the sequence diagram editor needs from the application it runs in, on top of what every diagram editor needs. */
public interface SequenceEditorHost extends EditorHost {
  /** @return the renderer which knows the colors of the host's change sets and the words of its language */
  SequenceDiagramRenderer renderer();

  /** @return the names of all change sets which the host knows, so that the editor can show what their colors look
   * like */
  List<String> changeSets();

  /** @return the names of the configurations which the user can choose a stereotype from, in the order the user
   * sees them */
  List<String> stereotypeConfigs();
/** @return the keys of the tagged values which a configuration of the host suggests for the lifelines which have it as   * stereotype, in the order the user knows them. A host which has none for it says so with an empty list. */  default List<String> tagKeysOf(String stereotypeConfig) {    return List.of();  }
}
