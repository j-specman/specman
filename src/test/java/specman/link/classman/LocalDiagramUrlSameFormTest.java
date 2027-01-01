package specman.link.classman;

import classman.diagram.common.model.v001.LocalDiagramUrl_V001;
import org.junit.jupiter.api.Test;
import specman.link.LinkLocation;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The URL of a link in a diagram to a diagram of its own document is the Specman link without a file, so that the two
 * can't drift apart. The check stands here because Classman must not know Specman, not even in its tests. */
class LocalDiagramUrlSameFormTest {
  /** A name with the characters which are escaped, and with a comma, is written alike. */
  @Test
  void nameWithEscapes() {
    String name = "100% `quoted`\nnext line, and more";

    assertEquals(ClassmanLink.of(LinkLocation.local(), "0a1b2c3d", name),
      new LocalDiagramUrl_V001("0a1b2c3d", name).url());
  }

  /** Without a name there is no comma in either. */
  @Test
  void withoutName() {
    assertEquals(ClassmanLink.of(LinkLocation.local(), "0a1b2c3d", null),
      new LocalDiagramUrl_V001("0a1b2c3d", "").url());
  }
}
