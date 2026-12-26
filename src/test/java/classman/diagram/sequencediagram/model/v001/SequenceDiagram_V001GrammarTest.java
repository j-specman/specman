package classman.diagram.sequencediagram.model.v001;

import classman.diagram.common.model.v001.io.ThrowingErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.atn.PredictionMode;
import org.antlr.v4.runtime.tree.ParseTree;
import org.antlr.v4.runtime.tree.Trees;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class SequenceDiagram_V001GrammarTest {

  private static ParseTree parse(String source) {
    SequenceDiagram_V001Lexer lexer = new SequenceDiagram_V001Lexer(CharStreams.fromString(source));
    lexer.removeErrorListeners();
    lexer.addErrorListener(new ThrowingErrorListener());
    SequenceDiagram_V001Parser parser = new SequenceDiagram_V001Parser(new CommonTokenStream(lexer));
    parser.removeErrorListeners();
    parser.addErrorListener(new ThrowingErrorListener());
    parser.getInterpreter().setPredictionMode(PredictionMode.LL_EXACT_AMBIG_DETECTION);
    return parser.sequenceDiagram();
  }

  private static String example(String name) throws IOException {
    try (InputStream in = SequenceDiagram_V001GrammarTest.class.getResourceAsStream(name + ".cld")) {
      return new String(in.readAllBytes(), StandardCharsets.UTF_8);
    }
  }

  private static int countIn(String source, int rule) {
    return Trees.findAllRuleNodes(parse(source), rule).size();
  }

  /** The example with three lifelines, two messages and a return parses without ambiguity. */
  @Test
  void exampleDiagram() throws IOException {
    String source = example("request-vacation");
    assertEquals(3, countIn(source, SequenceDiagram_V001Parser.RULE_lifeline));
    assertEquals(3, countIn(source, SequenceDiagram_V001Parser.RULE_message));
  }

  /** The example with all change marks parses without ambiguity. */
  @Test
  void changeMarksExample() throws IOException {
    parse(example("changes"));
  }

  /** A type reference without a type text is a syntax error. */
  @Test
  void typeReferenceWithoutType() {
    assertThrows(IllegalStateException.class,
        () -> parse("sequencediagram { lifeline A (11111111) type(0a0b0c0d) }"));
  }

  /** Keywords are fine as types, but a lifeline named like a keyword needs double quotes. */
  @Test
  void keywordsAsNames() {
    parse("sequencediagram { lifeline A : message lifeline \"return\" }");
    assertThrows(IllegalStateException.class, () -> parse("sequencediagram { lifeline return }"));
  }
}
