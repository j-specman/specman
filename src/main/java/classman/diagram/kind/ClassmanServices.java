package classman.diagram.kind;

import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.ChangeColors;
import classman.model.v001.shared.Metaclass_V001;

import java.util.List;

/** What the kinds of diagram need from the application they run in, and nobody else can tell: the colors of the
 * change sets, the stereotype configurations, and the words of the user's language. */
public interface ClassmanServices {
  /** Keys of the texts which {@link #text(String)} is asked for. */
  String EMPTY_DIAGRAM_KEY = "msg.classman.empty";
  String CLASS_RENDER_ERROR_KEY = "msg.classman.render.error";
  String SEQUENCE_RENDER_ERROR_KEY = "msg.sequence.render.error";
  String SKETCH_RENDER_ERROR_KEY = "msg.sketch.render.error";

  ChangeColors changeColors();

  StereotypeResolver stereotypes();

  /** @return the names of all change sets which the application knows */
  List<String> changeSets();

  /** @return the names of the configurations which the user can choose a stereotype from, in the order the user knows
   * them */
  List<String> stereotypeConfigs();

  /** @return the names of the configurations which can be given to an element of the metaclass. An application whose
   * configurations apply to everything says all of them, which is what this gives. */
  default List<String> stereotypeConfigsFor(Metaclass_V001 metaclass) {
    return stereotypeConfigs();
  }
/** @return the keys of the tagged values which the configuration suggests for the classes which have it as stereotype.   * An application whose configurations have none says so with an empty list, which is what this gives. */  default List<String> tagKeysOf(String stereotypeConfig) {    return List.of();  }

  /** @return the text for one of the keys above, in the language of the user */
  String text(String key);
}
