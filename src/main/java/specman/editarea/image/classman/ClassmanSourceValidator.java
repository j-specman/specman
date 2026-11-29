package specman.editarea.image.classman;

import classman.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.classdiagram.model.v001.io.ClassDiagramParser_V001;
import classman.classdiagram.model.v001.io.DiagramForm_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import specman.editarea.image.SourceValidator;

import static specman.i18n.Messages.i18n;

/** The rules Classman diagram source must follow to be accepted by Specman. A diagram without content is rendered as
 * a tiny empty picture, which the user could hardly find and click again. */
public class ClassmanSourceValidator implements SourceValidator {
  public static final String BACKTICK_MESSAGE_KEY = "msg.classman.backtick";
  public static final String EMPTY_MESSAGE_KEY = "msg.classman.empty";

  /** @return a message telling the user what is wrong with the source, or null if it is fine */
  @Override
  public String problemOf(String source) {
    if (source.indexOf('`') >= 0) {
      return i18n(BACKTICK_MESSAGE_KEY);
    }
    try {
      return switch (DiagramForm_V001.of(source)) {
        case CLASS_DIAGRAM -> classDiagramProblemOf(source);
        case SEQUENCE_DIAGRAM -> sequenceDiagramProblemOf(source);
      };
    }
    catch (IllegalArgumentException unknownForm) {
      return unknownForm.getMessage();
    }
  }

  private String classDiagramProblemOf(String source) {
    try {
      ClassDiagramModel_V001 model = new ClassDiagramParser_V001().parse(source);
      if (model.elements.isEmpty()) {
        return i18n(EMPTY_MESSAGE_KEY);
      }
      ClassmanRenderer.renderer().layout(model);
      return null;
    }
    catch (ClassDiagramParseException | IllegalArgumentException problem) {
      return problem.getMessage();
    }
  }

  private String sequenceDiagramProblemOf(String source) {
    try {
      SequenceDiagramModel_V001 model = new SequenceDiagramParser_V001().parse(source);
      if (model.elements.isEmpty()) {
        return i18n(EMPTY_MESSAGE_KEY);
      }
      ClassmanRenderer.sequenceRenderer().layout(model);
      return null;
    }
    catch (SequenceDiagramParseException | IllegalArgumentException problem) {
      return problem.getMessage();
    }
  }
}
