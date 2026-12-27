package specman.link.classman;

import classman.ClassmanArguments;
import common.process.JavaProcessStarter;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Starts Classman as a process of its own on a model file, showing one of its diagrams. Specman only reads model files,
 * so everything the user wants to change in one is done there. See {@link JavaProcessStarter} for how the process is
 * made. */
public class ClassmanInstanceStarter {
  private static final String MAIN_CLASS = "classman.Classman";

  private final JavaProcessStarter starter;

  public ClassmanInstanceStarter(File javaHome, String classPath) {
    this.starter = new JavaProcessStarter(javaHome, classPath, MAIN_CLASS);
  }

  /** @return a starter for the runtime and class path the running Specman has */
  public static ClassmanInstanceStarter ofRunningInstance() {
    return new ClassmanInstanceStarter(new File(System.getProperty("java.home")), System.getProperty("java.class.path"));
  }

  /** Starts the process, which keeps running when this one ends. */
  public void start(File modelFile, String diagramId) throws IOException {
    starter.start(arguments(modelFile, diagramId));
  }

  /** @return the command line {@link #start} runs */
  public List<String> commandLine(File modelFile, String diagramId) throws IOException {
    return starter.commandLine(arguments(modelFile, diagramId));
  }

  private static List<String> arguments(File modelFile, String diagramId) {
    return List.of(modelFile.getAbsolutePath(), ClassmanArguments.OPEN_DIAGRAM_OPTION, diagramId);
  }
}
