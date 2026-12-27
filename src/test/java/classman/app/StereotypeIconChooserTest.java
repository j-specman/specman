package classman.app;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The icon of a stereotype is an SVG which can be shown, kept as its markup. */
class StereotypeIconChooserTest {
  private static final String GOOD_SVG =
    "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\"><rect width=\"16\" height=\"16\"/></svg>";

  @Test
  void startsWithTheIconOfTheStereotype() {
    assertNull(new StereotypeIconChooser(null).iconSvg());
    assertEquals(GOOD_SVG, new StereotypeIconChooser(GOOD_SVG).iconSvg());
  }

  @Test
  void usableSvgBecomesTheIconAndIsAnnounced() {
    StereotypeIconChooser chooser = new StereotypeIconChooser(null);
    int[] calls = {0};
    chooser.whenChanged(() -> calls[0]++);

    assertTrue(chooser.use(GOOD_SVG));

    assertEquals(GOOD_SVG, chooser.iconSvg());
    assertEquals(1, calls[0]);
  }

  /** A text which is no SVG is refused, and the icon the stereotype had stays. */
  @Test
  void unusableSvgIsRefused() {
    StereotypeIconChooser chooser = new StereotypeIconChooser(GOOD_SVG);
    int[] calls = {0};
    chooser.whenChanged(() -> calls[0]++);

    assertFalse(chooser.use("this is no svg"));

    assertEquals(GOOD_SVG, chooser.iconSvg());
    assertEquals(0, calls[0]);
  }

  /** A file which somebody wrote may have an icon which can't be shown: the dialog still opens, and keeps the text. */
  @Test
  void brokenIconOfTheStereotypeDoesNotStopTheDialog() {
    StereotypeIconChooser chooser = new StereotypeIconChooser("this is no svg");

    assertEquals("this is no svg", chooser.iconSvg());
    assertEquals(AppTexts.STEREOTYPE_ICON_CAN_NOT_BE_SHOWN, chooser.notice());
  }

  @Test
  void largeSvgGetsAWarning() {
    StereotypeIconChooser chooser = new StereotypeIconChooser(null);
    assertTrue(chooser.notice() == null);

    chooser.use(GOOD_SVG.replace("<rect", "<!--" + "x".repeat(StereotypeIconChooser.SIZE_WARNING_BYTES) + "--><rect"));

    assertNotNull(chooser.notice());
    chooser.use(GOOD_SVG);
    assertTrue(chooser.notice() == null);
  }
}
