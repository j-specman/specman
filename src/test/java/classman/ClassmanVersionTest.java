package classman;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertNotEquals;

class ClassmanVersionTest {

  /** A missing or broken classman-version.properties gives "unknown", which would go unnoticed into every file written. */
  @Test
  void versionIsKnown() {
    assertNotEquals(ClassmanVersion.UNKNOWN_VERSION, ClassmanVersion.getVersion());
  }
}
