package specman.editarea.image.classman;

import classman.classdiagram.model.v001.change.SourceMarks_V001;
import classman.classdiagram.model.v001.io.DiagramForm_V001;
import classman.sequencediagram.model.v001.change.SequenceSourceMarks_V001;

/** Accepts, rejects and renames the change marks in the source of a Classman diagram, by the rules of its form. A source
 * whose form is not known stays as it is. */
final class ClassmanSourceMarks {
  private static final SourceMarks_V001 CLASS_DIAGRAM = new SourceMarks_V001();
  private static final SequenceSourceMarks_V001 SEQUENCE_DIAGRAM = new SequenceSourceMarks_V001();

  private ClassmanSourceMarks() {}

  /** @return the source with the marks of the change set accepted, the given source itself if there is nothing to accept */
  static String accepted(String source, String changeSet) {
    return switch (formOf(source)) {
      case CLASS_DIAGRAM -> CLASS_DIAGRAM.accepted(source, changeSet);
      case SEQUENCE_DIAGRAM -> SEQUENCE_DIAGRAM.accepted(source, changeSet);
      case null -> source;
    };
  }

  /** @return the source with the marks of the change set rejected, the given source itself if there is nothing to reject */
  static String rejected(String source, String changeSet) {
    return switch (formOf(source)) {
      case CLASS_DIAGRAM -> CLASS_DIAGRAM.rejected(source, changeSet);
      case SEQUENCE_DIAGRAM -> SEQUENCE_DIAGRAM.rejected(source, changeSet);
      case null -> source;
    };
  }

  /** @return the source with the marks of one change set given to another, the given source itself if there are none */
  static String renamed(String source, String from, String to) {
    return switch (formOf(source)) {
      case CLASS_DIAGRAM -> CLASS_DIAGRAM.renamed(source, from, to);
      case SEQUENCE_DIAGRAM -> SEQUENCE_DIAGRAM.renamed(source, from, to);
      case null -> source;
    };
  }

  /** @return null if the form of the source is not known */
  private static DiagramForm_V001 formOf(String source) {
    try {
      return DiagramForm_V001.of(source);
    }
    catch (IllegalArgumentException unknownForm) {
      return null;
    }
  }
}
