package classman;

import org.junit.jupiter.api.Test;

import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/** What Classman is started with: Specman starts it on a model file with the diagram to show. */
class ClassmanArgumentsTest {
  @Test
  void noArgumentsStartsEmptyModel() {
    ClassmanArguments arguments = ClassmanArguments.parse(new String[0]);

    assertNull(arguments.modelFile());
    assertNull(arguments.diagramId());
  }

  @Test
  void fileAndDiagram() {
    ClassmanArguments arguments = ClassmanArguments.parse(new String[] {"bank.clm", "--open-diagram", "aaaaaaaa"});

    assertEquals(Path.of("bank.clm"), arguments.modelFile());
    assertEquals("aaaaaaaa", arguments.diagramId());
  }

  /** The option may stand in front of the file as well. */
  @Test
  void optionBeforeFile() {
    ClassmanArguments arguments = ClassmanArguments.parse(new String[] {"--open-diagram", "aaaaaaaa", "bank.clm"});

    assertEquals(Path.of("bank.clm"), arguments.modelFile());
    assertEquals("aaaaaaaa", arguments.diagramId());
  }

  @Test
  void wrongArgumentsAreRefused() {
    assertThrows(IllegalArgumentException.class, () -> ClassmanArguments.parse(new String[] {"bank.clm", "--open-diagram"}));
    assertThrows(IllegalArgumentException.class, () -> ClassmanArguments.parse(new String[] {"--open-diagram", "aaaaaaaa"}));
    assertThrows(IllegalArgumentException.class, () -> ClassmanArguments.parse(new String[] {"bank.clm", "--unknown"}));
    assertThrows(IllegalArgumentException.class, () -> ClassmanArguments.parse(new String[] {"a.clm", "b.clm"}));
  }
}
