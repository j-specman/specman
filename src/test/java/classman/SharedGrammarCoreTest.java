package classman;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The grammars of all diagram forms spell the shared core, see "Diagram Forms and Their Grammars" in the concept, the
 * same way. Each grammar stays complete on its own on purpose, so a change of the core has to be made in every one. */
class SharedGrammarCoreTest {
  private static final Path GRAMMARS = Path.of("src/main/antlr4/classman");

  /** Rules and tokens which a form takes over unchanged, if it has them. */
  private static final List<String> SHARED = List.of(
    "diagramName", "name", "wordOrString", "changeMark", "textChange", "backupText", "bareMultiplicity", "widthSpec",
    "ELEMENT_ID", "HEX_ID", "NUMBER", "NAME", "QUOTED_STRING", "WS", "LINE_COMMENT", "HEX",
    "WAS", "CHANGE", "AT", "WIDTH", "NOTE", "ANCHOR", "LINE", "ROUTE", "TOP", "RIGHT", "BOTTOM", "LEFT", "DOT", "AT_SIGN", "PERCENT", "STEREOTYPE", "ARROW", "DOTDOT", "STAR", "COMMA", "COLON", "EQUALS", "LPAREN", "RPAREN", "LBRACE",
    "RBRACE", "settingsSpec", "SETTINGS", "ZOOM", "styleSpec", "styleEntry", "STYLE", "FILL", "TEXTCOLOR", "LINECOLOR", "FONT", "FONTSIZE", "taggedValues", "taggedValue", "attachRoute", "attachAnchor", "linePoint", "anchor", "side", "waypoint", "labelPosition",
    "box", "shapeHead", "shapeText", "placeSpec", "extentSpec", "sizeSpec", "radiusSpec", "textLook", "alignSpec", "outlineSpec",
    "outlineEntry", "BOX", "SIZE", "RADIUS", "ALIGN", "CENTER", "MIDDLE", "BOLD", "ITALIC", "LINE_WORD", "DASHED", "DOTTED", "SKETCHY",
    "link", "LINK");

  /** Rules and tokens which the model file (.clm) takes over unchanged from the class diagram, and only from it. */
  private static final List<String> CLASS_CORE = List.of(
    "classDecl", "classBody", "member", "attribute", "method", "methodName", "parameters", "parameter", "parameterText",
    "visibility", "infos", "info", "infoText", "multiplicity", "word",
    "CLASS", "INTERFACE", "ENUM", "ASSOCCLASS", "ASSOCIATION", "AGGREGATION", "COMPOSITION", "EXTENDS", "IMPLEMENTS",
    "DEPENDENCY", "BACK_ARROW", "BOTH_ARROW", "ELLIPSIS", "LBRACK", "RBRACK", "PLUS", "MINUS", "HASH", "TILDE", "HIDDEN_MARK");

  /** Same name, same body in every grammar which has it. */
  @Test
  void sharedRulesAreSpelledAlike() throws IOException {
    Map<Path, GrammarRules> grammars = grammars();
    assertTrue(grammars.size() >= 2, "Grammars found: " + grammars.keySet());
    List<String> drifts = new ArrayList<>();
    for (String name : SHARED) {
      Map<String, List<Path>> filesByBody = new LinkedHashMap<>();
      grammars.forEach((file, rules) -> {
        String body = rules.bodyOf(name);
        if (body != null) {
          filesByBody.computeIfAbsent(body, key -> new ArrayList<>()).add(file.getFileName());
        }
      });
      assertFalse(filesByBody.isEmpty(), name + " is in no grammar, so this test can't see it");
      if (filesByBody.size() > 1) {
        drifts.add(name + " differs: " + filesByBody);
      }
    }
    assertEquals(List.of(), drifts, "Change the core in every grammar, or take the rule out of the shared ones");
  }

  /** The members of a class are written in the model file as in the class diagram. */
  @Test
  void classCoreIsSpelledAlikeInModelAndDiagram() throws IOException {
    Map<Path, GrammarRules> grammars = grammars();
    GrammarRules diagram = rulesOf(grammars, "ClassDiagram_V001.g4");
    GrammarRules model = rulesOf(grammars, "ClassmanModel_V001.g4");
    List<String> drifts = new ArrayList<>();
    for (String name : CLASS_CORE) {
      assertTrue(diagram.bodyOf(name) != null, name + " is not in the class diagram grammar");
      if (!diagram.bodyOf(name).equals(model.bodyOf(name))) {
        drifts.add(name);
      }
    }
    assertEquals(List.of(), drifts, "Change the rule in ClassDiagram_V001.g4 and ClassmanModel_V001.g4 alike");
  }

  private static GrammarRules rulesOf(Map<Path, GrammarRules> grammars, String fileName) {
    return grammars.entrySet().stream()
      .filter(entry -> entry.getKey().getFileName().toString().equals(fileName))
      .map(Map.Entry::getValue)
      .findFirst()
      .orElseThrow(() -> new AssertionError(fileName + " not found in " + grammars.keySet()));
  }

  private static Map<Path, GrammarRules> grammars() throws IOException {
    Map<Path, GrammarRules> grammars = new LinkedHashMap<>();
    try (Stream<Path> files = Files.walk(GRAMMARS)) {
      for (Path file : files.filter(path -> path.toString().endsWith(".g4")).sorted().toList()) {
        grammars.put(file, new GrammarRules(file));
      }
    }
    return grammars;
  }
}
