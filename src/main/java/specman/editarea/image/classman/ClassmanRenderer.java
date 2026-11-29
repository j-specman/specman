package specman.editarea.image.classman;

import classman.classdiagram.model.v001.io.DiagramForm_V001;
import classman.classdiagram.render.DiagramRenderer;
import classman.classdiagram.render.Scene;
import classman.sequencediagram.render.SequenceDiagramRenderer;

import static specman.i18n.Messages.i18n;

/** Gives Classman what only Specman knows for rendering a diagram: the colors of the change sets and the language.
 * Tells by the envelope of the source which form of diagram it is. */
public final class ClassmanRenderer {
  private ClassmanRenderer() {}

  /** @return the scene of the diagram, or of a picture of the problem if the source can't be drawn */
  public static Scene renderScene(String source) {
    try {
      return switch (DiagramForm_V001.of(source)) {
        case CLASS_DIAGRAM -> renderer().render(source);
        case SEQUENCE_DIAGRAM -> sequenceRenderer().render(source);
      };
    }
    catch (IllegalArgumentException unknownForm) {
      return renderer().problemScene(unknownForm.getMessage());
    }
  }

  /** @return the scene which stands for a linked diagram that can't be shown */
  static Scene renderLinkPlaceholder(String link, String problem) {
    return renderer().renderLinkPlaceholder(link, problem);
  }

  static DiagramRenderer renderer() {
    return new DiagramRenderer(new ClassmanChangeColors(), new ClassmanStereotypes(), i18n("msg.classman.render.error"));
  }

  static SequenceDiagramRenderer sequenceRenderer() {
    return new SequenceDiagramRenderer(new ClassmanChangeColors(), i18n("msg.sequence.render.error"));
  }
}
