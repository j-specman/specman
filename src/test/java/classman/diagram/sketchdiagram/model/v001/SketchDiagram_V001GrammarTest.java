package classman.diagram.sketchdiagram.model.v001;

import classman.diagram.common.model.v001.io.ThrowingErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.atn.PredictionMode;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SketchDiagram_V001GrammarTest {

  private static ParseTree parse(String source) {
    SketchDiagram_V001Lexer lexer = new SketchDiagram_V001Lexer(CharStreams.fromString(source));
    lexer.removeErrorListeners();
    lexer.addErrorListener(new ThrowingErrorListener());
    SketchDiagram_V001Parser parser = new SketchDiagram_V001Parser(new CommonTokenStream(lexer));
    parser.removeErrorListeners();
    parser.addErrorListener(new ThrowingErrorListener());
    parser.getInterpreter().setPredictionMode(PredictionMode.LL_EXACT_AMBIG_DETECTION);
    return parser.sketchDiagram();
  }

  private static int countIn(String source, int rule) {
    return Trees.findAllRuleNodes(parse(source), rule).size();
  }

  /** One element of each kind parses without ambiguity, also where a line outline follows a line element. */
  @Test
  void allKindsOfElements() {
    String source = "sketchdiagram \"Gesture\" (a1b2c3d4) {\n"
      + "  settings { grid=10 }\n"
      + "  box (b1b1b1b1) at(40, 30) size(120, 60) radius=12 align(center, middle) bold \"Save\"\n"
      + "  ellipse (e1e1e1e1) at(200, 30) size(80, 60) style(fill=\"#fff2b3\") line(width=2, dashed) \"OK\"\n"
      + "  text at(40, 120) width=160 italic \"Hint\"\n"
      + "  line (a0a0a0a1) from b1b1b1b1@25% via (180, 60) to e1e1e1e1 arrows(end) line(width=2, dotted)\n"
      + "  line from (10, 200) via (50, 200) (30, 240) to (10, 200) style(fill=\"#ffe0e0\")\n"
      + "  line from (0, 0) to (5, 5) line(dashed)\n"
      + "  line (a0a0a0a2) from (0, 0) to (5, 5)\n"
      + "  group (9f9f9f9f) { box at(0, 300) size(30, 30)\n group { text at(1, 2) width=3 } }\n"
      + "}\n";
    assertEquals(2, countIn(source, SketchDiagram_V001Parser.RULE_box));
    assertEquals(1, countIn(source, SketchDiagram_V001Parser.RULE_ellipse));
    assertEquals(4, countIn(source, SketchDiagram_V001Parser.RULE_lineElement));
    assertEquals(2, countIn(source, SketchDiagram_V001Parser.RULE_group));
  }

  /** The sketch keywords are plain words where a word is expected, for example as the name of a font or change set. */
  @Test
  void keywordsAsWords() {
    parse("sketchdiagram { box change(added, box) at(0, 0) size(1, 1) style(font=group) }");
  }

  /** Only a box has a radius, only boxes and ellipses have an outline. */
  @Test
  void kindsHaveOnlyTheirParts() {
    assertThrows(IllegalStateException.class, () -> parse("sketchdiagram { ellipse at(0, 0) size(1, 1) radius=3 }"));
    assertThrows(IllegalStateException.class, () -> parse("sketchdiagram { text at(0, 0) width=5 line(dashed) }"));
  }

  /** An element needs a place and a width. */
  @Test
  void placeAndWidthRequired() {
    assertThrows(IllegalStateException.class, () -> parse("sketchdiagram { box size(1, 1) }"));
    assertThrows(IllegalStateException.class, () -> parse("sketchdiagram { box at(0, 0) }"));
  }

  /** A line needs a start and an end. */
  @Test
  void lineNeedsBothEnds() {
    assertThrows(IllegalStateException.class, () -> parse("sketchdiagram { line from (0, 0) }"));
  }
}
