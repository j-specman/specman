package classman.diagram.common.editor;

import org.junit.jupiter.api.Test;

import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** A color of the style dialog for an element which has no color of that kind without a choice, as the background of a
 * text field of a sketch. */
class ColorChoiceTest {
  private final EditorTexts texts = new EditorTexts(Locale.ENGLISH);

  /** The dialog can be built, the color shown for "standard" is no color at all (transparent). */
  @Test
  void colorWithoutStandardShowsTransparent() {
    ColorChoice choice = new ColorChoice("Fill", null, null, texts, color -> { });

    assertEquals(ColorChoice.NO_COLOR, choice.shownColor());
  }

  /** A color which was chosen is shown, and taking it back shows the transparent standard again. */
  @Test
  void chosenColorCanBeTakenBack() {
    ColorChoice choice = new ColorChoice("Fill", null, "#ff0000", texts, color -> { });

    assertEquals("#ff0000", choice.shownColor());
    choice.showStandard();

    assertEquals(ColorChoice.NO_COLOR, choice.shownColor());
  }
}
