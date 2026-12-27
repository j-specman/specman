package classman;

import java.nio.file.Path;

/** What Classman is started with: the model file to open, which may be missing, and the diagram to show right away,
 * which the option {@value #OPEN_DIAGRAM_OPTION} followed by its ID names. */
public final class ClassmanArguments {
  public static final String OPEN_DIAGRAM_OPTION = "--open-diagram";

  private final Path modelFile;
  private final String diagramId;

  private ClassmanArguments(Path modelFile, String diagramId) {
    this.modelFile = modelFile;
    this.diagramId = diagramId;
  }

  /** @throws IllegalArgumentException if an option is unknown or has no value, or if there is more than one file, or a
   * diagram without a file to look for it in */
  public static ClassmanArguments parse(String[] args) {
    Path modelFile = null;
    String diagramId = null;
    for (int i = 0; i < args.length; i++) {
      if (OPEN_DIAGRAM_OPTION.equals(args[i])) {
        if (i + 1 >= args.length) {
          throw new IllegalArgumentException(OPEN_DIAGRAM_OPTION + " needs the ID of a diagram");
        }
        diagramId = args[++i];
      }
      else if (args[i].startsWith("--")) {
        throw new IllegalArgumentException("Unknown option " + args[i]);
      }
      else if (modelFile == null) {
        modelFile = Path.of(args[i]);
      }
      else {
        throw new IllegalArgumentException("Only one model file can be opened, but there is also " + args[i]);
      }
    }
    if (diagramId != null && modelFile == null) {
      throw new IllegalArgumentException(OPEN_DIAGRAM_OPTION + " needs a model file");
    }
    return new ClassmanArguments(modelFile, diagramId);
  }

  /** @return the model file to open, null if Classman starts with an empty model */
  public Path modelFile() { return modelFile; }

  /** @return the ID of the diagram to show after the model file is open, null if there is none */
  public String diagramId() { return diagramId; }
}
