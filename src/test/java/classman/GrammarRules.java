package classman;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/** The rules and tokens of an ANTLR grammar file, by name, in the form they are compared: without comments, with
 * blanks collapsed. */
class GrammarRules {
  private final Map<String, String> bodyByName = new LinkedHashMap<>();

  GrammarRules(Path grammarFile) throws IOException {
    for (String rule : splitIntoRules(Files.readString(grammarFile))) {
      int colon = rule.indexOf(':');
      if (colon > 0) {
        String name = rule.substring(0, colon).replaceFirst("^\\s*fragment\\s+", "").trim();
        bodyByName.put(name, rule.substring(colon + 1).replaceAll("\\s+", " ").trim());
      }
    }
  }

  /** @return the body of the rule or token, null if the grammar doesn't define it */
  String bodyOf(String name) {
    return bodyByName.get(name);
  }

  /** Cuts the text at the semicolons and drops the comments. Inside a quoted literal like ';' or '//' neither counts. */
  private static List<String> splitIntoRules(String text) {
    List<String> rules = new ArrayList<>();
    StringBuilder current = new StringBuilder();
    boolean inLiteral = false;
    int i = 0;
    while (i < text.length()) {
      char c = text.charAt(i);
      if (inLiteral) {
        current.append(c);
        if (c == '\\' && i + 1 < text.length()) {
          current.append(text.charAt(++i));
        }
        else if (c == '\'') {
          inLiteral = false;
        }
      }
      else if (text.startsWith("//", i)) {
        i = endOfLine(text, i);
        continue;
      }
      else if (text.startsWith("/*", i)) {
        int end = text.indexOf("*/", i + 2);
        i = end < 0 ? text.length() : end + 2;
        continue;
      }
      else if (c == ';') {
        rules.add(current.toString());
        current.setLength(0);
      }
      else {
        current.append(c);
        inLiteral = c == '\'';
      }
      i++;
    }
    return rules;
  }

  private static int endOfLine(String text, int from) {
    int end = from;
    while (end < text.length() && text.charAt(end) != '\n') {
      end++;
    }
    return end;
  }
}
