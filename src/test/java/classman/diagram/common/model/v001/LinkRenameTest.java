package classman.diagram.common.model.v001;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The name which the user types for a link: an own name, or none, so that the link shows what it leads to. */
class LinkRenameTest {
  private static LinkModel_V001 diagramLink() {
    return new LinkModel_V001(0, 0, "classman://#bbbbbbbb,Ablauf");
  }

  /** A name which differs from the name of the diagram is a name of its own. */
  @Test
  void otherNameIsOwn() {
    LinkModel_V001 link = diagramLink();

    assertTrue(link.rename("Mein Name"));

    assertEquals("Mein Name", link.name);
    assertEquals("Mein Name", link.displayName());
  }

  /** The name of the diagram, or no text, is no name of its own: the link follows the diagram again. */
  @Test
  void nameOfDiagramOrEmptyFollowsDiagram() {
    LinkModel_V001 link = diagramLink();
    link.name = "Mein Name";

    assertTrue(link.rename("Ablauf"));
    assertNull(link.name);

    link.name = "Mein Name";
    assertTrue(link.rename("  "));
    assertNull(link.name);
    assertEquals("Ablauf", link.displayName());
  }

  /** Typing the text which is shown anyway changes nothing, for a link to a diagram and for any other. */
  @Test
  void shownTextChangesNothing() {
    LinkModel_V001 web = new LinkModel_V001(0, 0, "http://example.org");

    assertFalse(diagramLink().rename("Ablauf"));
    assertFalse(web.rename("http://example.org"));
    assertNull(web.name);
  }

  /** A link to anything else takes any name, and empty brings back the URL. */
  @Test
  void otherLinkHasFreeName() {
    LinkModel_V001 web = new LinkModel_V001(0, 0, "http://example.org");

    assertTrue(web.rename("Wiki"));
    assertEquals("Wiki", web.displayName());
    assertTrue(web.rename(""));
    assertEquals("http://example.org", web.displayName());
  }
}
