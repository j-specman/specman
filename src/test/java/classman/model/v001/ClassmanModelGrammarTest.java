package classman.model.v001;

import org.antlr.v4.runtime.BaseErrorListener;
import org.antlr.v4.runtime.CharStreams;
import org.antlr.v4.runtime.CommonTokenStream;
import org.antlr.v4.runtime.RecognitionException;
import org.antlr.v4.runtime.Recognizer;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The grammar of the .clm file reads the hand-written sample which has all sections and all diagram kinds. */
class ClassmanModelGrammarTest {
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");

  /** The sample is read without a single syntax error. */
  @Test
  void sampleParsesWithoutErrors() throws IOException {
    List<String> errors = new ArrayList<>();

    parse(errors);

    assertEquals(List.of(), errors);
  }

  /** Each diagram head names ID, kind and name, and the package which the diagram lies in. */
  @Test
  void diagramHeadsNameIdKindAndPackage() throws IOException {
    ClassmanModel_V001Parser.ClmContext clm = parse(new ArrayList<>());

    List<String> heads = new ArrayList<>();
    for (ClassmanModel_V001Parser.DiagramEnvelopeContext diagram : clm.diagramsSection().diagramEnvelope()) {
      String parent = diagram.parentRef == null ? "-" : diagram.parentRef.HEX_ID().getText();
      heads.add(diagram.diagramId.getText() + " " + diagram.kind.getText() + " " + parent);
    }

    assertEquals(List.of(
      "(aaaaaaaa) classdiagram 22220000",
      "(bbbbbbbb) sequencediagram 22220000",
      "(cccccccc) sketchdiagram -"), heads);
  }

  /** The settings in front of the first marker are entries of key and value. */
  @Test
  void settingsAreKeyValueEntries() throws IOException {
    ClassmanModel_V001Parser.ClmContext clm = parse(new ArrayList<>());

    List<String> entries = new ArrayList<>();
    for (ClassmanModel_V001Parser.SettingEntryContext entry : clm.settingsSpec().settingEntry()) {
      entries.add(entry.settingKey.getText() + "=" + entry.getChild(2).getText());
    }

    assertEquals(List.of("name=\"Bank\"", "changeModeEnabled=false"), entries);
  }

  /** A package lies in its parent by an in-reference, not by nesting. */
  @Test
  void packagesReferToTheirParentById() throws IOException {
    ClassmanModel_V001Parser.ClmContext clm = parse(new ArrayList<>());

    List<String> packages = new ArrayList<>();
    for (ClassmanModel_V001Parser.ModelElementContext element : clm.modelSection().modelElement()) {
      ClassmanModel_V001Parser.PackageDeclContext packageDecl = element.packageDecl();
      if (packageDecl != null) {
        String parent = packageDecl.parentRef == null ? "-" : packageDecl.parentRef.HEX_ID().getText();
        packages.add(packageDecl.name().getText() + " in " + parent);
      }
    }

    assertEquals(List.of("Billing in -", "Core in 11110000"), packages);
  }

  private static ClassmanModel_V001Parser.ClmContext parse(List<String> errors) throws IOException {
    BaseErrorListener collector = new BaseErrorListener() {
      @Override
      public void syntaxError(Recognizer<?, ?> recognizer, Object offendingSymbol, int line, int charPositionInLine,
                              String msg, RecognitionException e) {
        errors.add(line + ":" + charPositionInLine + " " + msg);
      }
    };
    ClassmanModel_V001Lexer lexer = new ClassmanModel_V001Lexer(CharStreams.fromPath(SAMPLE));
    lexer.removeErrorListeners();
    lexer.addErrorListener(collector);
    ClassmanModel_V001Parser parser = new ClassmanModel_V001Parser(new CommonTokenStream(lexer));
    parser.removeErrorListeners();
    parser.addErrorListener(collector);
    return parser.clm();
  }
}
