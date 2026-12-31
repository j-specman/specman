package classman.diagram.kind;

import org.junit.jupiter.api.Test;

import static classman.diagram.kind.SequenceDiagramKind.KIND_SEQUENCE;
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
    assertTrue(problem.getMessage().contains(KIND_SEQUENCE), problem.getMessage());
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

  private static String lateSelfMessage(String extension) {
    return """
        sequencediagram {
          lifeline A (aaaaaaaa) at(100)
          lifeline B (bbbbbbbb) at(300)
          message (a0000001) aaaaaaaa -> bbbbbbbb "call" arrives(b0000001)
          return (a0000002) bbbbbbbb -> aaaaaaaa leaves(b0000001)
          message (a0000003) y=400 bbbbbbbb -> bbbbbbbb "late" leaves(b0000001) arrives(b0000002)
          activation (b0000001) bbbbbbbb from a0000001 to a0000002%s
          activation (b0000002) bbbbbbbb from a0000003 to a0000003
        }""".formatted(extension);
  }

  /** An arrow end which names a bar that doesn't reach it would hang in the air: that is a problem of the diagram, which
   * the sanitizer tells, and it names the message. A bar which is long enough through its extension is fine. */
  @Test
  void endBeyondItsBarIsAProblem() {
    String problem = kinds.problemOf(lateSelfMessage(""));

    assertTrue(problem != null && problem.contains("a0000003") && problem.contains("b0000001"), problem);
    assertEquals(null, kinds.problemOf(lateSelfMessage(" extend=400")));
  }

  /** A bar which a self message starts lies in the bar which the message leaves. A self message behind the return which
   * ends that bar, with the bar stretched just to its departure, lets the new bar reach out: that is reported too. */
  @Test
  void nestedBarOutOfItsOuterBarIsAProblem() {
    String source = """
        sequencediagram {
          lifeline A (aaaaaaaa) at(100)
          lifeline B (bbbbbbbb) at(300)
          message (a0000001) aaaaaaaa -> bbbbbbbb "call" arrives(b0000001)
          return (a0000002) y=200 bbbbbbbb -> aaaaaaaa leaves(b0000001)
          message (a0000003) y=240 bbbbbbbb -> bbbbbbbb "late" leaves(b0000001) arrives(b0000002)
          activation (b0000001) bbbbbbbb from a0000001 to a0000002 extend=%d
          activation (b0000002) bbbbbbbb from a0000003 to a0000003
        }""";

    String problem = kinds.problemOf(source.formatted(40));

    assertTrue(problem != null && problem.contains("b0000002") && problem.contains("reaches out"), problem);
    assertEquals(null, kinds.problemOf(source.formatted(120)));
  }
}
