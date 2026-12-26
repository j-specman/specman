package classman.diagram.common.editor;

import org.junit.jupiter.api.Test;

import java.awt.Image;
import java.awt.image.BufferedImage;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

class EditorIconsTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  /** The window gets the logo in every size of the list, and it is really painted: the yellow ring of the logo is
   * opaque at the middle of the image. */
  @Test
  void logoImagesHaveAllSizesAndShowTheLogo() {
    List<Image> images = EditorIcons.logoImages();

    assertEquals(EditorIcons.LOGO_SIZES.length, images.size());
    for (int i = 0; i < images.size(); i++) {
      BufferedImage image = (BufferedImage) images.get(i);
      int size = EditorIcons.LOGO_SIZES[i];
      assertEquals(size, image.getWidth());
      assertEquals(255, image.getRGB(size / 2, size / 2) >>> 24, "opaque in the middle at size " + size);
    }
  }
}
