package classman.diagram.common.editor;

import classman.diagram.common.model.v001.LinkModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The tool tip of a link shows where it leads, and what is wrong if the diagram is not in the model. */
class LinkTipTest {
  private static final Point2D ON_LINK = new Point2D.Double(10, 10);
  private static final String URL = "classman://#bbbbbbbb,Kunden";
  private final EditorTexts texts = new EditorTexts(Locale.ENGLISH);

  private LinkTip tipOver(LinkModel_V001 link, boolean isKnown) {
    return new LinkTip(at -> at == ON_LINK ? link : null, id -> isKnown, texts);
  }

  /** A link to a diagram which exists shows the URL. */
  @Test
  void goodLinkShowsUrl() {
    assertEquals(URL, tipOver(new LinkModel_V001(0, 0, URL), true).at(ON_LINK));
  }

  /** A link to a diagram which is not in the model says so before the URL, which tells which one is missing. */
  @Test
  void brokenLinkSaysWhatIsWrong() {
    String tip = tipOver(new LinkModel_V001(0, 0, URL), false).at(ON_LINK);

    assertTrue(tip.endsWith(": " + URL), tip);
    assertTrue(tip.startsWith(texts.get("link.problem.unknown")), tip);
  }

  /** A link to anything else is never said to be broken, it cannot be known. */
  @Test
  void foreignLinkShowsUrlOnly() {
    assertEquals("http://example.org", tipOver(new LinkModel_V001(0, 0, "http://example.org"), false).at(ON_LINK));
  }

  /** Away from a link there is no tip. */
  @Test
  void noTipAwayFromLink() {
    assertNull(tipOver(new LinkModel_V001(0, 0, URL), true).at(new Point2D.Double(99, 99)));
  }
}
