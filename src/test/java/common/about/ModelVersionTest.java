package common.about;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

class ModelVersionTest {

  /** The version is what follows the last underscore of the name of the root class. */
  @Test
  void versionSuffix() {
    assertEquals("V002", ModelVersion.suffixOf("DiagramModel_V002"));
    assertEquals("V001", ModelVersion.suffixOf("ClassmanModel_V001"));
  }

  /** A name without a version suffix is a mistake which must not show a wrong version. */
  @Test
  void missingSuffix() {
    assertThrows(IllegalArgumentException.class, () -> ModelVersion.suffixOf("DiagramModel"));
    assertThrows(IllegalArgumentException.class, () -> ModelVersion.suffixOf("DiagramModel_"));
  }
}
