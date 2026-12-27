package headless.links;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import specman.link.classman.ClassmanInstanceStarter;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** Works on a fake Java runtime in a temporary directory, no process is started. */
class ClassmanInstanceStarterTest {
  private static final String CLASS_PATH = "app/specman.jar;app/lib.jar";

  @TempDir
  Path javaHome;

  /** The new process runs the Classman main class with the class path of Specman and gets the model file and the diagram. */
  @Test
  void testCommandLineStartsClassmanOnDiagram() throws IOException {
    Files.createDirectory(javaHome.resolve("bin"));
    Files.createFile(javaHome.resolve("bin").resolve("javaw.exe"));
    File modelFile = new File("bank.clm");

    List<String> commandLine = new ClassmanInstanceStarter(javaHome.toFile(), CLASS_PATH).commandLine(modelFile, "aaaaaaaa");

    assertEquals(List.of(javaHome.resolve("bin").resolve("javaw.exe").toString(), "-Dfile.encoding=UTF-8", "-cp", CLASS_PATH,
      "classman.Classman", modelFile.getAbsolutePath(), "--open-diagram", "aaaaaaaa"), commandLine);
  }
}
