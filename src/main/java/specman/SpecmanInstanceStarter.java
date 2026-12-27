package specman;

import common.process.JavaProcessStarter;

import java.io.File;
import java.io.IOException;
import java.util.List;

/** Starts another Specman process which opens a link. A Specman instance shows one model only, so a link to another
 * file needs an instance of its own. See {@link JavaProcessStarter} for how the new process is made. */
public class SpecmanInstanceStarter {
  private static final String MAIN_CLASS = "specman.Specman";

  private final JavaProcessStarter starter;

  public SpecmanInstanceStarter(File javaHome, String classPath) {
    this.starter = new JavaProcessStarter(javaHome, classPath, MAIN_CLASS);
  }

  /** @return a starter for the runtime and class path the running instance has */
  public static SpecmanInstanceStarter ofRunningInstance() {
    return new SpecmanInstanceStarter(new File(System.getProperty("java.home")), System.getProperty("java.class.path"));
  }

  /** Starts the process, which keeps running when this one ends. */
  public void start(String link) throws IOException {
    starter.start(List.of(link));
  }

  /** @return the command line {@link #start(String)} runs */
  public List<String> commandLine(String link) throws IOException {
    return starter.commandLine(List.of(link));
  }
}
