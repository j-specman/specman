package classman.diagram.common.render;

import org.junit.jupiter.api.Test;

import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A vector graphic which is faded shows paler in the picture and says so in the SVG file. */
class SceneVectorImageFadeTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static final String BLUE_SVG = "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"10\" height=\"10\">"
    + "<rect width=\"10\" height=\"10\" fill=\"#0000ff\"/></svg>";

  private static Scene sceneOf(SceneVectorImage image) {
    return new Scene(List.of(image), 0, 0, 10, 10);
  }

  private static SceneVectorImage image() {
    return new SceneVectorImage(0, 0, 10, 10, VectorImage.of(BLUE_SVG));
  }

  /** The graphic is not faded unless it is asked to be. */
  @Test
  void opaqueByDefault() {
    assertEquals(1.0, image().opacity);
  }

  /** The faded copy keeps place, size and graphic, and keeps its fading when it is moved. */
  @Test
  void fadedCopyKeepsTheRest() {
    SceneVectorImage faded = image().faded(0.4).translated(5, 6);

    assertEquals(0.4, faded.opacity);
    assertEquals(5, faded.x);
    assertEquals(6, faded.y);
    assertEquals(10, faded.width);
  }

  /** Painted at half opacity, blue on white is a lighter blue. */
  @Test
  void pictureIsPaler() {
    Scene scene = sceneOf(image().faded(0.5));
    SvgFrame frame = SvgFrame.of(scene);

    BufferedImage picture = SceneBitmap.of(scene, 1);
    int pixel = picture.getRGB((int) (5 - frame.x), (int) (5 - frame.y));

    assertTrue(((pixel >> 16) & 0xff) > 100, Integer.toHexString(pixel));
    assertEquals(0xff, pixel & 0xff);
  }

  /** The SVG file gets the opacity only for a faded graphic. */
  @Test
  void svgHasOpacityOnlyWhenFaded() {
    String faded = new SceneSvgWriter().write(sceneOf(image().faded(0.4)));
    String plain = new SceneSvgWriter().write(sceneOf(image()));

    assertTrue(faded.contains("opacity=\"0.4\""), faded);
    assertFalse(plain.contains("opacity"), plain);
  }
}
