package classman.diagram.common.render;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The painter of the editor and the bitmap of a scene paint the new shapes as the SVG describes them. */
class SceneShapesBitmapTest {
  private static final int RED = 0xff0000;
  private static final int WHITE = 0xffffff;
  /** The bitmap has the margin of the SVG around the scene, so a point of the scene is this far inside. */
  private static final int MARGIN = (int) DiagramStyle.SVG_MARGIN;

  private BufferedImage bitmapOf(AbstractSceneElement element) {
    return SceneBitmap.of(new Scene(List.of(element), 0, 0, 100, 50), 1);
  }

  private int rgbAt(BufferedImage image, int x, int y) {
    return image.getRGB(x + MARGIN, y + MARGIN) & 0xffffff;
  }

  /** The fill of an ellipse reaches its middle but not the corners of its rectangle. */
  @Test
  void ellipseWithoutCorners() {
    BufferedImage image = bitmapOf(new SceneEllipse(0, 0, 80, 40, "#ff0000", null, 1));
    assertEquals(RED, rgbAt(image, 40, 20));
    assertEquals(RED, rgbAt(image, 40, 1));
    assertEquals(WHITE, rgbAt(image, 1, 1));
    assertEquals(WHITE, rgbAt(image, 78, 38));
  }

  /** A rounded rectangle cuts off its corners, a sharp one is filled up to them. */
  @Test
  void roundedCornersCutOff() {
    SceneRectangle sharp = new SceneRectangle(0, 0, 40, 40, "#ff0000", null);
    assertEquals(RED, rgbAt(bitmapOf(sharp), 1, 1));
    BufferedImage rounded = bitmapOf(sharp.withCornerRadius(15));
    assertEquals(WHITE, rgbAt(rounded, 1, 1));
    assertEquals(RED, rgbAt(rounded, 20, 20));
    assertEquals(RED, rgbAt(rounded, 20, 1));
  }

  /** Along a horizontal line the share of painted pixels is largest for solid, smaller for dashed, smallest for dotted. */
  @Test
  void patternsDifferInPaintedShare() {
    double solid = paintedShare(LinePattern.SOLID);
    double dashed = paintedShare(LinePattern.DASHED);
    double dotted = paintedShare(LinePattern.DOTTED);
    assertTrue(solid > 0.99, "solid " + solid);
    assertTrue(dashed > 0.45 && dashed < 0.65, "dashed " + dashed);
    assertTrue(dotted > 0.25 && dotted < 0.40, "dotted " + dotted);
  }

  private double paintedShare(LinePattern pattern) {
    BufferedImage image = bitmapOf(new SceneLine(0, 20, 100, 20, pattern, "#000000", 2));
    int painted = 0;
    for (int x = 0; x < 100; x++) {
      if ((rgbAt(image, x, 20) & 0xff) < 0x80) {
        painted++;
      }
    }
    return painted / 100.0;
  }
}
