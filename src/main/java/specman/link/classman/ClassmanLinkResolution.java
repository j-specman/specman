package specman.link.classman;

import classman.diagram.common.profile.FileStereotypeProfile;

import java.io.File;

/** The result of following a Classman link: the file and its text, and what is wrong if the link doesn't lead to a
 * class diagram. For a link into a model file the text is the source of the diagram as the file has it, and the profile
 * of the file comes along, which names the stereotypes of the diagram. */
public final class ClassmanLinkResolution {
  private final File file;
  private final String source;
  private final ClassmanLinkProblem problem;
  private final String problemDetail;
  private final String diagramId;
  private final String diagramName;
  private final FileStereotypeProfile profile;

  private ClassmanLinkResolution(File file, String source, ClassmanLinkProblem problem, String problemDetail,
                                 String diagramId, String diagramName, FileStereotypeProfile profile) {
    this.file = file;
    this.source = source;
    this.problem = problem;
    this.problemDetail = problemDetail;
    this.diagramId = diagramId;
    this.diagramName = diagramName;
    this.profile = profile;
  }

  static ClassmanLinkResolution ok(File file, String source, String diagramId, String diagramName) {
    return new ClassmanLinkResolution(file, source, null, null, diagramId, diagramName, null);
  }

  static ClassmanLinkResolution okInModel(File file, String diagramSource, String diagramId, String diagramName,
                                          FileStereotypeProfile profile) {
    return new ClassmanLinkResolution(file, diagramSource, null, null, diagramId, diagramName, profile);
  }

  static ClassmanLinkResolution broken(File file, ClassmanLinkProblem problem, String problemDetail) {
    return new ClassmanLinkResolution(file, null, problem, problemDetail, null, null, null);
  }

  static ClassmanLinkResolution invalid(File file, String source, String parserMessage) {
    return new ClassmanLinkResolution(file, source, ClassmanLinkProblem.NOT_A_DIAGRAM, parserMessage, null, null, null);
  }

  /** @return true if the link leads to a file with a class diagram */
  public boolean isOk() { return problem == null; }

  /** @return true if the link leads into a model file, which Specman only reads */
  public boolean isInModelFile() { return profile != null; }

  /** @return the profile of the model file, null if the link doesn't lead into one */
  public FileStereotypeProfile profile() { return profile; }

  /** @return the file the link leads to, null if there is none, e.g. for an alias nobody knows */
  public File file() { return file; }

  /** @return the text of the file, or of the diagram if the file is a model file; null if it wasn't read */
  public String source() { return source; }

  /** @return what is wrong, null if the link leads to a class diagram */
  public ClassmanLinkProblem problem() { return problem; }

  /** @return what the problem is about, see {@link ClassmanLinkProblem}, null if there is none */
  public String problemDetail() { return problemDetail; }

  /** @return what is wrong, in the language of the user, null if the link leads to a class diagram */
  public String problemText() { return problem == null ? null : problem.describe(problemDetail); }

  /** @return the ID of the diagram in the file, null if it has none or the link doesn't lead to a diagram */
  public String diagramId() { return diagramId; }

  /** @return the name of the diagram in the file, null if it has none or the link doesn't lead to a diagram */
  public String diagramName() { return diagramName; }
}
