package classman.model.v001.io;

import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.StereotypeModel_V001;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Takes the profile and single diagrams out of the text of a .clm file without reading the rest, for whoever shows a
 * diagram and has no use for the model: the file can be big and have hundreds of diagrams. The sections are found by their
 * markers, which stand in column 0, see ClassmanModel_V001.g4. Only the part which is asked for goes through the parser,
 * wrapped in the markers it needs, so that the rest of the file may even be unreadable. */
public final class ClmFileExcerpts {
  private static final String MODEL_MARK = "=== MODEL ===\n";
  private static final String DIAGRAMS_MARK = "=== DIAGRAMS ===\n";
  private static final String CLOSING_BACKTICK_NOT_FOUND = "The diagram is not closed by a backtick: ";

  private final String text;
  private final ClassmanModelParser_V001 parser = new ClassmanModelParser_V001();

  public ClmFileExcerpts(String fileText) {
    this.text = fileText;
  }

  /** @return the stereotypes of the profile
   * @throws ClassmanModelParseException if the file has no profile section or the profile can't be read */
  public List<StereotypeModel_V001> profile() throws ClassmanModelParseException {
    int profileStart = startOfMarker("PROFILE", 0);
    int modelStart = startOfMarker("MODEL", profileStart);
    String profileSection = text.substring(profileStart, modelStart);
    return parser.parse(profileSection + MODEL_MARK + DIAGRAMS_MARK).stereotypes;
  }

  /** @return the diagram with the ID, null if the file has none
   * @throws ClassmanModelParseException if the file has no diagrams section or the diagram can't be read */
  public DiagramEnvelopeModel_V001 diagram(String id) throws ClassmanModelParseException {
    int diagramsStart = startOfMarker("DIAGRAMS", 0);
    Matcher head = Pattern.compile("(?m)^diagram \\(" + Pattern.quote(id) + "\\)").matcher(text);
    if (!head.find(diagramsStart)) {
      return null;
    }
    int opening = text.indexOf('`', head.start());
    int closing = opening < 0 ? -1 : text.indexOf('`', opening + 1);
    if (closing < 0) {
      throw new ClassmanModelParseException(CLOSING_BACKTICK_NOT_FOUND + id);
    }
    String envelope = text.substring(head.start(), closing + 1);
    List<DiagramEnvelopeModel_V001> diagrams =
      parser.parse("=== PROFILE ===\n" + MODEL_MARK + DIAGRAMS_MARK + envelope + "\n").diagrams;
    return diagrams.get(0);
  }

  private int startOfMarker(String name, int from) throws ClassmanModelParseException {
    Matcher marker = Pattern.compile("(?m)^=== " + name + " ===[ \\t]*$").matcher(text);
    if (!marker.find(from)) {
      throw new ClassmanModelParseException("The file has no section === " + name + " ===");
    }
    return marker.start();
  }
}
