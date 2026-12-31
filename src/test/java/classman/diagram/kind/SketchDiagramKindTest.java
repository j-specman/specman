package classman.diagram.kind;

import classman.diagram.common.render.Scene;
import org.junit.jupiter.api.Test;

import java.util.List;

import static classman.diagram.kind.SketchDiagramKind.KIND_SKETCH;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SketchDiagramKindTest {
  private static final String SKETCH = """
      sketchdiagram "Gesture" (a1b2c3d4) {
          box (b1b1b1b1) at(40, 30) size(120, 60) "Save"
          ellipse (e1e1e1e1) at(200, 30) size(80, 60) "OK"
          line from b1b1b1b1 to e1e1e1e1 arrows(end)
      }""";

  private final DiagramKinds kinds = new DiagramKinds(new NoServices());

  /** The first word tells the kind, and the sketch is the third one beside the class and the sequence diagram. */
  @Test
  void kindOfFirstWord() {
    assertSame(kinds.sketchDiagram, kinds.kindOf("sketchdiagram { }"));
    assertSame(kinds.sketchDiagram, kinds.kindWithKeyword(KIND_SKETCH));
  }

  /** A diagram which can be drawn has no problem. */
  @Test
  void drawableSketchHasNoProblem() {
    assertNull(kinds.problemOf(SKETCH));
  }

  /** A diagram without elements is told to be empty, with the text the host gives. */
  @Test
  void emptySketchHasProblem() {
    assertEquals(ClassmanServices.EMPTY_DIAGRAM_KEY, kinds.problemOf(kinds.sketchDiagram.emptySource()));
  }

  /** What the grammar can't tell is reported: a double ID, a line glued to nothing. */
  @Test
  void ruleViolationsAreProblems() {
    String doubled = "sketchdiagram { box (b1b1b1b1) at(0, 0) size(9, 9)\n box (b1b1b1b1) at(20, 0) size(9, 9) }";
    String unglued = "sketchdiagram { line from 99999999 to (5, 5) }";

    assertTrue(kinds.problemOf(doubled).contains("b1b1b1b1"), kinds.problemOf(doubled));
    assertTrue(kinds.problemOf(unglued).contains("99999999"), kinds.problemOf(unglued));
  }

  /** A syntax error is the problem, with its message. */
  @Test
  void syntaxErrorIsProblem() {
    assertTrue(kinds.problemOf("sketchdiagram { box at( }").startsWith("line 1"));
  }

  /** The picture of a diagram has an extent, the picture of a problem too. */
  @Test
  void renderedSketchHasAnExtent() {
    Scene scene = kinds.render(SKETCH);

    assertTrue(scene.width > 0 && scene.height > 0);
  }

  /** The ID and the name which links refer to are read from the source. */
  @Test
  void headerIsRead() {
    DiagramHeader header = kinds.headerOf(SKETCH);

    assertEquals("a1b2c3d4", header.id);
    assertEquals("Gesture", header.name);
    assertThrows(IllegalArgumentException.class, () -> kinds.headerOf("sketchdiagram { box at( }"));
  }

  /** A new diagram has an ID from the start, a different one every time. */
  @Test
  void emptySourceHasAnId() {
    String first = kinds.sketchDiagram.emptySource();

    assertTrue(first.matches("sketchdiagram \\([0-9a-f]{8}\\) \\{\n\n}"), first);
    assertNotEquals(first, kinds.sketchDiagram.emptySource());
  }

  /** A sketch has no stereotypes, so it uses no configuration of the host. */
  @Test
  void sketchUsesNoConfigs() {
    assertTrue(kinds.configsUsedIn(SKETCH).isEmpty());
    assertEquals(SKETCH, kinds.withoutConfigs(SKETCH, List.of("any")));
  }

  /** The source is complete as it is written, so the sanitizer leaves it alone. */
  @Test
  void sanitizerLeavesSourceAlone() {
    assertEquals(SKETCH, kinds.sanitized(SKETCH));
  }
}
