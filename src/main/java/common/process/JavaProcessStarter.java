package common.process;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** Starts another process of a main class of the running application. The new process is made like the running one:
 * same Java runtime, same class path. It keeps running when this one ends, and its output is dropped, nobody reads it. */
public class JavaProcessStarter {
  private static final String FILE_ENCODING_OPTION = "-Dfile.encoding=UTF-8";
  private static final List<String> JAVA_EXECUTABLES = List.of("javaw.exe", "java.exe", "java");

  private final File javaHome;
  private final String classPath;
  private final String mainClass;

  public JavaProcessStarter(File javaHome, String classPath, String mainClass) {
    this.javaHome = javaHome;
    this.classPath = classPath;
    this.mainClass = mainClass;
  }

  /** @return a starter for the runtime and class path the running application has */
  public static JavaProcessStarter ofRunningApplication(String mainClass) {
    return new JavaProcessStarter(new File(System.getProperty("java.home")), System.getProperty("java.class.path"),
      mainClass);
  }

  public void start(List<String> arguments) throws IOException {
    ProcessBuilder builder = new ProcessBuilder(commandLine(arguments));
    builder.redirectOutput(ProcessBuilder.Redirect.DISCARD);
    builder.redirectError(ProcessBuilder.Redirect.DISCARD);
    builder.start();
  }

  /** @return the command line {@link #start} runs */
  public List<String> commandLine(List<String> arguments) throws IOException {
    List<String> commandLine = new ArrayList<>(List.of(javaExecutable().getPath(), FILE_ENCODING_OPTION, "-cp", classPath,
      mainClass));
    commandLine.addAll(arguments);
    return commandLine;
  }

  /** @return the first Java executable of the runtime, preferably the one which doesn't open a console window */
  private File javaExecutable() throws IOException {
    for (String name : JAVA_EXECUTABLES) {
      File executable = new File(new File(javaHome, "bin"), name);
      if (executable.isFile()) {
        return executable;
      }
    }
    throw new IOException("No Java executable found in " + javaHome);
  }
}
