package classman.diagram.common.model.v001;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The URL of a link to a diagram of the document: the ID, and the name behind the first comma. */
class LocalDiagramUrlTest {
  /** The ID and the name are read, and the name may hold commas. */
  @Test
  void idAndName() {
    LocalDiagramUrl_V001 url = LocalDiagramUrl_V001.parse("classman://#0a1b2c3d,Konto, eroeffnen (Variante 2)");

    assertEquals("0a1b2c3d", url.diagramId);
    assertEquals("Konto, eroeffnen (Variante 2)", url.name);
  }

  /** A URL without name has no comma, and the name is empty. */
  @Test
  void withoutName() {
    LocalDiagramUrl_V001 url = LocalDiagramUrl_V001.parse("classman://#0a1b2c3d");

    assertEquals("", url.name);
    assertEquals("classman://#0a1b2c3d", url.url());
  }

  /** Writing gives back what reading took, also for a name with the characters which are escaped. */
  @Test
  void roundTripOfEscapedName() {
    String name = "100% `quoted`\nnext line";

    LocalDiagramUrl_V001 url = LocalDiagramUrl_V001.parse(new LocalDiagramUrl_V001("0a1b2c3d", name).url());

    assertEquals(name, url.name);
    assertFalse(url.url().contains("\n") || url.url().contains("`"), url.url());
  }

  /** Only a URL which starts with the prefix is the one of a link to a diagram of the document. */
  @Test
  void recognizedByItsStart() {
    assertTrue(LocalDiagramUrl_V001.isLocalDiagramUrl("classman://#0a1b2c3d,x"));
    assertFalse(LocalDiagramUrl_V001.isLocalDiagramUrl("classman://other.clm#0a1b2c3d,x"));
    assertFalse(LocalDiagramUrl_V001.isLocalDiagramUrl("http://example.org"));
  }

  /** An ID which isn't eight hex characters is refused. */
  @Test
  void badIds() {
    assertThrows(IllegalArgumentException.class, () -> LocalDiagramUrl_V001.parse("classman://#0a1b2c3,x"));
    assertThrows(IllegalArgumentException.class, () -> LocalDiagramUrl_V001.parse("classman://#0A1B2C3D,x"));
    assertThrows(IllegalArgumentException.class, () -> LocalDiagramUrl_V001.parse("classman://#0a1b2c3d4,x"));
    assertThrows(IllegalArgumentException.class, () -> LocalDiagramUrl_V001.parse("classman://#"));
  }
}
