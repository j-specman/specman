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
  private static final String CLOSING_BACKTICK_NOT_FOUND = "The diagram is not closed by a backtick: ";

  /** The head of a diagram up to and including the backtick which opens its content. */
  private static final Pattern DIAGRAM_HEAD = Pattern.compile("(?m)^diagram \\([0-9a-f]{8}\\)[^`\\n]*`");

  private final String text;
  private final ClassmanModelParser_V001 parser = new ClassmanModelParser_V001();

  public ClmFileExcerpts(String fileText) {
    this.text = fileText;
  }

  /** @return the stereotypes of the profile
   * @throws ClassmanModelParseException if the file has no profile section or the profile can't be read */
  public List<StereotypeModel_V001> profile() throws ClassmanModelParseException {
    int profileStart = startOfMarker(ClmSection_V001.PROFILE, 0);
    int modelStart = startOfMarker(ClmSection_V001.MODEL, profileStart);
    String profileSection = text.substring(profileStart, modelStart);
    return parser.parse(profileSection + ClmSection_V001.MODEL.line() + ClmSection_V001.DIAGRAMS.line()).stereotypes;
  }

  /** @return the diagram with the ID, null if the file has none
   * @throws ClassmanModelParseException if the file has no diagrams section or the diagram can't be read */
  public DiagramEnvelopeModel_V001 diagram(String id) throws ClassmanModelParseException {
    int diagramsStart = startOfMarker(ClmSection_V001.DIAGRAMS, 0);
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
      parser.parse(emptySections() + envelope + "\n").diagrams;
    return diagrams.get(0);
  }

  /** @return the diagrams in the order of the file with kind, name and ID, but without source: only the head of each is
   * read, so a model with hundreds of diagrams costs next to nothing, and the content of none is ever looked at
   * @throws ClassmanModelParseException if the file has no diagrams section or a head can't be read */
  public List<DiagramEnvelopeModel_V001> diagramHeads() throws ClassmanModelParseException {
    int diagramsStart = startOfMarker(ClmSection_V001.DIAGRAMS, 0);
    StringBuilder heads = new StringBuilder(emptySections());
    Matcher head = DIAGRAM_HEAD.matcher(text);
    int searchFrom = diagramsStart;
    while (head.find(searchFrom)) {
      heads.append(head.group()).append("`\n");
      int closing = text.indexOf('`', head.end());
      if (closing < 0) {
        throw new ClassmanModelParseException(CLOSING_BACKTICK_NOT_FOUND + head.group());
      }
      searchFrom = closing + 1;
    }
    return parser.parse(heads.toString()).diagrams;
  }

  /** @return the marker lines of the sections which a text needs to be read at all, so that a part of a file can be wrapped
   * in them */
  private static String emptySections() {
    return ClmSection_V001.PROFILE.line() + ClmSection_V001.MODEL.line() + ClmSection_V001.DIAGRAMS.line();
  }

  private int startOfMarker(ClmSection_V001 section, int from) throws ClassmanModelParseException {
    Matcher marker = Pattern.compile("(?m)^" + Pattern.quote(section.marker()) + "[ \\t]*$").matcher(text);
    if (!marker.find(from)) {
      throw new ClassmanModelParseException("The file has no section " + section.marker());
    }
    return marker.start();
  }
}
