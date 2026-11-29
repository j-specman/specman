package classman.form;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class DiagramFormsTest {
  private final DiagramForms forms = new DiagramForms(new NoServices());

  /** The first word of the source tells the form. */
  @Test
  void formOfFirstWord() {
    assertSame(forms.classDiagram, forms.formOf("classdiagram \"Orders\" { }"));
    assertSame(forms.sequenceDiagram, forms.formOf("sequencediagram { }"));
  }

  /** Blanks, the envelope and other comments in front of the first word don't count, and the envelope doesn't decide. */
  @Test
  void commentsInFront() {
    assertSame(forms.sequenceDiagram, forms.formOf(
        "\n  \n// {\"classmanVersion\":\"0.1\",\"modelType\":\"ClassDiagramModel_V001\"}\n// more\n\nsequencediagram { }"));
  }

  /** Only the first word counts, not a keyword further down. */
  @Test
  void laterWordsDontCount() {
    assertSame(forms.classDiagram, forms.formOf("classdiagram { note \"sequencediagram\" }"));
  }

  /** A source without any word is left to the class diagram parser, which reports the syntax error. */
  @Test
  void sourceWithoutWord() {
    assertSame(forms.classDiagram, forms.formOf(""));
    assertSame(forms.classDiagram, forms.formOf("// only a comment\n"));
  }

  /** A first word which is no diagram keyword is refused, and the message names the ones which exist. */
  @Test
  void unknownFirstWord() {
    IllegalArgumentException problem = assertThrows(IllegalArgumentException.class,
        () -> forms.formOf("flowdiagram { }"));

    assertTrue(problem.getMessage().contains("flowdiagram"), problem.getMessage());
    assertTrue(problem.getMessage().contains("sequencediagram"), problem.getMessage());
  }

  /** An unknown form is a problem to tell, and the source keeps its marks. */
  @Test
  void unknownFormIsHandledWithoutException() {
    String source = "flowdiagram { }";

    assertTrue(forms.problemOf(source).contains("flowdiagram"));
    assertEquals(source, forms.accepted(source, "set"));
    assertEquals(source, forms.rejected(source, "set"));
    assertEquals(source, forms.renamed(source, "set", "other"));
  }
}
