package classman;

import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The model is the lower layer: the diagrams are views on it and refer to it, never the other way round. */
class ClassmanLayeringTest {
  private static final Path MODEL_MAIN = Path.of("src/main/java/classman/model");
  private static final Path MODEL_TEST = Path.of("src/test/java/classman/model");
  private static final Pattern COMMENTS = Pattern.compile("/\\*.*?\\*/|//[^\\n]*", Pattern.DOTALL);
  private static final Pattern DIAGRAM_PACKAGE = Pattern.compile("(?<![\\w.])classman\\.diagram\\b");

  @Test
  void modelMainCodeKnowsNoDiagram() throws IOException {
    assertNoDiagramReferencesIn(MODEL_MAIN);
  }

  @Test
  void modelTestCodeKnowsNoDiagram() throws IOException {
    assertNoDiagramReferencesIn(MODEL_TEST);
  }

  private static void assertNoDiagramReferencesIn(Path root) throws IOException {
    List<Path> sources = javaFilesIn(root);
    assertTrue(sources.size() > 10, "no Java files found below " + root.toAbsolutePath());
    List<String> offenders = sources.stream()
      .filter(ClassmanLayeringTest::refersToDiagram)
      .map(Path::toString)
      .collect(Collectors.toList());
    assertEquals(List.of(), offenders);
  }

  private static List<Path> javaFilesIn(Path root) throws IOException {
    try (Stream<Path> files = Files.walk(root)) {
      return files.filter(file -> file.toString().endsWith(".java")).collect(Collectors.toList());
    }
  }

  private static boolean refersToDiagram(Path file) {
    try {
      String code = COMMENTS.matcher(Files.readString(file, StandardCharsets.UTF_8)).replaceAll("");
      return DIAGRAM_PACKAGE.matcher(code).find();
    }
    catch (IOException e) {
      throw new IllegalStateException(file.toString(), e);
    }
  }
}
