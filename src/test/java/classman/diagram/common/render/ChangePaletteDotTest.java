package classman.diagram.common.render;

import org.junit.jupiter.api.Test;

import java.awt.Color;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The small dots which tell a change set are drawn in a stronger color than the marks on the diagrams, because they
 * are so small: the color of the change set with its saturation raised, as the menus of Specman do. */
class ChangePaletteDotTest {
  private static final double DELTA = 0.01;
  private static final float STRONG_SATURATION = 0.8f;

  private final ChangePalette palette = new ChangePalette(new PaletteChangeColors());

  private static float[] hsb(String hex) {
    Color color = SceneColor.parse(hex);
    return Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
  }

  /** A pale change set gets the saturation of a strong one, and keeps hue and brightness. */
  @Test
  void dotOfPaleSetIsSaturated() {
    float[] set = hsb(palette.strong("blue"));

    float[] dot = hsb(palette.dot("blue"));

    assertEquals(STRONG_SATURATION, dot[1], DELTA);
    assertEquals(set[0], dot[0], DELTA);
    assertEquals(set[2], dot[2], DELTA);
  }

  /** Every change set of the palette has a dot which is saturated. */
  @Test
  void dotsOfAllSetsAreSaturated() {
    for (String changeSet : new String[] {"yellow", "lilac", "blue", "orange", "pink"}) {
      assertEquals(STRONG_SATURATION, hsb(palette.dot(changeSet))[1], DELTA, changeSet);
    }
  }

  /** A change set which is not known has the gray color for unknown change sets, also as dot. */
  @Test
  void dotOfUnknownSetIsUnknownColor() {
    assertEquals(DiagramStyle.UNKNOWN_CHANGE_COLOR, palette.dot("nobody"));
  }

  /** An application which tells only the strong colors gets dots in exactly those. */
  @Test
  void dotFallsBackToStrongColor() {
    ChangePalette plain = new ChangePalette(changeSet -> "#336699");

    assertEquals("#336699", plain.dot("any"));
  }
}
