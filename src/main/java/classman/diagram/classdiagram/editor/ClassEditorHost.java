package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.editor.EditorHost;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** What the class diagram editor needs from the application it runs in, on top of what every diagram editor needs. */
public interface ClassEditorHost extends EditorHost {
  /** @return the renderer which knows the colors of the host's change sets and the words of its language */
  DiagramRenderer renderer();

  /** @return the names of all change sets which the host knows, so that the editor can show what their colors look
   * like */
  List<String> changeSets();

  /** @return the names of the configurations which the user can choose a stereotype from, in the order the user
   * knows them. The renderer tells what each of them looks like, see {@link #renderer()}. */
  List<String> stereotypeConfigs();

  /** @return the names of the configurations which the user can choose a stereotype from for an element of the
   * metaclass. A host whose configurations apply to everything says all of them, which is what this gives. */
  default List<String> stereotypeConfigsFor(Metaclass_V001 metaclass) {
    return stereotypeConfigs();
  }
/** @return the keys of the tagged values which a configuration of the host suggests for the classes which have it as   * stereotype, in the order the user knows them. A host which has none for it says so with an empty list. */  default List<String> tagKeysOf(String stereotypeConfig) {    return List.of();  }
}
