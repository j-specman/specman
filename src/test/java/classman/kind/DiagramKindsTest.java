package classman.kind;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagramKindsTest {
  private final DiagramKinds kinds = new DiagramKinds(new NoServices());

  /** The first word of the source tells the kind. */
  @Test
  void kindOfFirstWord() {
    assertSame(kinds.classDiagram, kinds.kindOf("classdiagram \"Orders\" { }"));
    assertSame(kinds.sequenceDiagram, kinds.kindOf("sequencediagram { }"));
  }

  /** Blanks, the envelope and other comments in front of the first word don't count, and the envelope doesn't decide. */
  @Test
  void commentsInFront() {
    assertSame(kinds.sequenceDiagram, kinds.kindOf(
        "\n  \n// {\"classmanVersion\":\"0.1\",\"modelType\":\"ClassDiagramModel_V001\"}\n// more\n\nsequencediagram { }"));
  }

  /** Only the first word counts, not a keyword further down. */
  @Test
  void laterWordsDontCount() {
    assertSame(kinds.classDiagram, kinds.kindOf("classdiagram { note \"sequencediagram\" }"));
  }

  /** A source without any word is left to the class diagram parser, which reports the syntax error. */
  @Test
  void sourceWithoutWord() {
    assertSame(kinds.classDiagram, kinds.kindOf(""));
    assertSame(kinds.classDiagram, kinds.kindOf("// only a comment\n"));
  }

  /** A first word which is no diagram keyword is refused, and the message names the ones which exist. */
  @Test
  void unknownFirstWord() {
    IllegalArgumentException problem = assertThrows(IllegalArgumentException.class,
        () -> kinds.kindOf("flowdiagram { }"));

    assertTrue(problem.getMessage().contains("flowdiagram"), problem.getMessage());
    assertTrue(problem.getMessage().contains("sequencediagram"), problem.getMessage());
  }

  /** An unknown kind is a problem to tell, and the source keeps its marks. */
  @Test
  void unknownFormIsHandledWithoutException() {
    String source = "flowdiagram { }";

    assertTrue(kinds.problemOf(source).contains("flowdiagram"));
    assertEquals(source, kinds.accepted(source, "set"));
    assertEquals(source, kinds.rejected(source, "set"));
    assertEquals(source, kinds.renamed(source, "set", "other"));
  }
}
