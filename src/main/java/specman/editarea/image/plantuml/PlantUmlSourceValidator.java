package specman.editarea.image.plantuml;

import net.sourceforge.plantuml.syntax.SyntaxChecker;
import specman.editarea.image.SourceValidator;
import net.sourceforge.plantuml.syntax.SyntaxResult;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import static specman.i18n.Messages.i18n;

/** The rules PlantUML source must follow to be accepted by Specman. */
public class PlantUmlSourceValidator implements SourceValidator {
  public static final String BACKTICK_MESSAGE_KEY = "msg.plantuml.backtick";
  public static final String PRAGMA_MESSAGE_KEY = "msg.plantuml.pragma";
  public static final String EMPTY_MESSAGE_KEY = "msg.plantuml.empty";
  public static final String MULTIPLE_DIAGRAMS_MESSAGE_KEY = "msg.plantuml.multiple";
  public static final String MARKERS_MESSAGE_KEY = "msg.plantuml.markers";

  private static final Pattern START_MARKER = Pattern.compile("@start(\\w+)\\b.*", Pattern.CASE_INSENSITIVE);
  private static final Pattern PRAGMA = Pattern.compile("^\\s*!pragma\\b", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
  private static final Pattern START_MARKER_LINE = Pattern.compile("^\\s*@startuml\\b", Pattern.CASE_INSENSITIVE | Pattern.MULTILINE);
  private static final Pattern BLOCK_COMMENT = Pattern.compile("/'.*?'/", Pattern.DOTALL);
  private static final Pattern START_OR_END_MARKER = Pattern.compile("@(startuml|enduml)\\b.*", Pattern.CASE_INSENSITIVE);

  /** @return a message telling the user what is wrong with the source, or null if it is fine */
  @Override
  public String problemOf(String source) {
    String violationKey = violationMessageKey(source);
    return violationKey != null ? i18n(violationKey) : syntaxProblem(source);
  }

  /** Backticks delimit the source in the model file, and Specman chooses the layout engine. A diagram without
   * content is rendered as a tiny empty picture, which the user could hardly find and click again. An area shows
   * exactly one diagram. */
  public String violationMessageKey(String source) {
    if (source.indexOf('`') >= 0) {
      return BACKTICK_MESSAGE_KEY;
    }
    if (PRAGMA.matcher(source).find()) {
      return PRAGMA_MESSAGE_KEY;
    }
    if (startMarkerCount(source) > 1) {
      return MULTIPLE_DIAGRAMS_MESSAGE_KEY;
    }
    if (hasNoContent(source)) {
      return EMPTY_MESSAGE_KEY;
    }
    return null;
  }

  private long startMarkerCount(String source) {
    return START_MARKER_LINE.matcher(BLOCK_COMMENT.matcher(source).replaceAll("")).results().count();
  }

  /** Nothing but the start and end markers, comments and blank lines. */
  private boolean hasNoContent(String source) {
    String withoutBlockComments = BLOCK_COMMENT.matcher(source).replaceAll("");
    return withoutBlockComments.lines()
      .map(String::strip)
      .filter(line -> !line.isEmpty() && !line.startsWith("'"))
      .allMatch(line -> START_OR_END_MARKER.matcher(line).matches());
  }

  /** @return PlantUML's description of the syntax error with its line number, or null if the source is fine */
  public String syntaxProblem(String source) {
    String markerProblem = markerProblem(source);
    if (markerProblem != null) {
      return markerProblem;
    }
    PlantUmlRenderer.useModelFileDirectory();
    // The checker's fair variant, because the strict one only knows @startuml and rejects e.g. @startsalt. But the
    // fair one accepts every line starting with "@end" as the end, even with text following, see markerProblem.
    SyntaxResult result = SyntaxChecker.checkSyntaxFair(source);
    if (!result.isError()) {
      return null;
    }
    String errors = String.join(" ", result.getErrors());
    // PlantUML counts lines from zero, starting with the line containing @startuml
    int line = result.getLineLocation() != null ? result.getLineLocation().getPosition() + 1 : 1;
    return i18n("msg.plantuml.syntax", line, errors);
  }

  /** The first line must be @start followed by the kind of the diagram, the last line the matching @end, e.g.
   * {@code @startsalt} and {@code @endsalt}. @return a message if that is not so, or null */
  private String markerProblem(String source) {
    List<String> lines = source.lines().map(String::strip).filter(line -> !line.isEmpty()).toList();
    Matcher start = lines.isEmpty() ? null : START_MARKER.matcher(lines.get(0));
    if (start == null || !start.matches()) {
      return i18n(MARKERS_MESSAGE_KEY, "uml");
    }
    String kind = start.group(1);
    if (!lines.get(lines.size() - 1).equalsIgnoreCase("@end" + kind)) {
      return i18n(MARKERS_MESSAGE_KEY, kind);
    }
    return null;
  }
}
