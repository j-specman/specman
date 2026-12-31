package classman.model.v001.io;

import classman.ClassmanVersion;
import org.junit.jupiter.api.Test;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The properties of the written file which agents and scripts rely on when they cut it with grep and sed. */
class ClassmanModelFormatContractTest {
  private static final Path SAMPLE = Path.of("src/test/resources/classman/model/v001/sample.clm");

  /** The first line is the JSON envelope comment which names the model type. */
  @Test
  void envelopeLine() throws Exception {
    assertEquals("// {\"classmanVersion\":\"" + ClassmanVersion.getVersion() + "\",\"modelType\":\"ClassmanModel_V001\"}", written().get(0));
  }

  /** Each marker stands alone in column 0, once, in the fixed order. */
  @Test
  void markersInOrder() throws Exception {
    List<String> markers = new ArrayList<>();
    for (String line : written()) {
      if (line.startsWith("===")) {
        markers.add(line);
      }
    }

    assertEquals(List.of("=== PROFILE ===", "=== MODEL ===", "=== DIAGRAMS ===", "=== APPENDIX ==="), markers);
  }

  /** The head of a diagram starts with its ID in column 0 and opens the source with a backtick at its end. */
  @Test
  void diagramHeads() throws Exception {
    List<String> heads = new ArrayList<>();
    for (String line : written()) {
      if (line.startsWith("diagram (")) {
        heads.add(line);
      }
    }

    assertEquals(3, heads.size());
    for (String head : heads) {
      assertTrue(head.matches("diagram \\([0-9a-f]{8}\\) [a-z]+ .*`"), head);
    }
  }

  /** A line with a single backtick closes a diagram, so there is one for each head. */
  @Test
  void backtickLines() throws Exception {
    int closings = 0;
    for (String line : written()) {
      if (line.equals("`")) {
        closings++;
      }
    }

    assertEquals(3, closings);
  }

  /** Outside of the diagram sources no line is indented, so a line starts with the word of its element. */
  @Test
  void noIndentOutsideSources() throws Exception {
    boolean inSource = false;
    for (String line : written()) {
      if (inSource) {
        inSource = !line.equals("`");
        continue;
      }
      assertTrue(line.isEmpty() || !Character.isWhitespace(line.charAt(0)), "Indented: " + line);
      inSource = line.startsWith("diagram (");
    }
  }

  private static List<String> written() throws IOException, ClassmanModelParseException {
    String text = new ClassmanModelSerializer_V001().serialize(new ClassmanModelParser_V001().parse(Files.readString(SAMPLE)));
    return List.of(text.split("\n", -1));
  }
}
