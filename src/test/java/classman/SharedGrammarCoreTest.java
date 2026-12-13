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
    "RBRACE", "settingsSpec", "SETTINGS", "ZOOM", "styleSpec", "styleEntry", "STYLE", "FILL", "TEXTCOLOR", "LINECOLOR", "FONT", "FONTSIZE", "taggedValues", "taggedValue", "attachRoute", "attachAnchor", "linePoint", "anchor", "side", "waypoint", "labelPosition");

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
