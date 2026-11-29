package classman.classdiagram.model.v001.io;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagramForm_V001Test {

  /** The first word of the source tells the form. */
  @Test
  void formOfFirstWord() {
    assertEquals(DiagramForm_V001.CLASS_DIAGRAM, DiagramForm_V001.of("classdiagram \"Orders\" { }"));
    assertEquals(DiagramForm_V001.SEQUENCE_DIAGRAM, DiagramForm_V001.of("sequencediagram { }"));
  }

  /** Blanks, the envelope and other comments in front of the first word don't count, and the envelope doesn't decide. */
  @Test
  void commentsInFront() {
    assertEquals(DiagramForm_V001.SEQUENCE_DIAGRAM, DiagramForm_V001.of(
        "\n  \n// {\"classmanVersion\":\"0.1\",\"modelType\":\"ClassDiagramModel_V001\"}\n// more\n\nsequencediagram { }"));
  }

  /** Only the first word counts, not a keyword further down. */
  @Test
  void laterWordsDontCount() {
    assertEquals(DiagramForm_V001.CLASS_DIAGRAM, DiagramForm_V001.of("classdiagram { note \"sequencediagram\" }"));
  }

  /** A source without any word is left to the class diagram parser, which reports the syntax error. */
  @Test
  void sourceWithoutWord() {
    assertEquals(DiagramForm_V001.CLASS_DIAGRAM, DiagramForm_V001.of(""));
    assertEquals(DiagramForm_V001.CLASS_DIAGRAM, DiagramForm_V001.of("// only a comment\n"));
  }

  /** A first word which is no diagram keyword is refused, and the message names the ones which exist. */
  @Test
  void unknownFirstWord() {
    IllegalArgumentException problem = assertThrows(IllegalArgumentException.class,
        () -> DiagramForm_V001.of("flowdiagram { }"));

    assertTrue(problem.getMessage().contains("flowdiagram"), problem.getMessage());
    assertTrue(problem.getMessage().contains("sequencediagram"), problem.getMessage());
  }
}
