package classman.common.editor;

import classman.common.render.Scene;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.awt.Dimension;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The canvas of a diagram editor does not shrink while the diagram is edited: it grows with the diagram, and keeps its size
 * when the diagram gets smaller again. */
class DiagramCanvasTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private static Scene sceneOf(double width, double height) {
    return new Scene(List.of(), 0, 0, width, height);
  }

  private static Dimension sizeAfter(Scene... scenes) throws Exception {
    Dimension[] size = new Dimension[1];
    SwingUtilities.invokeAndWait(() -> {
      DiagramCanvas canvas = new DiagramCanvas(scenes[0]);
      for (int i = 1; i < scenes.length; i++) {
        canvas.setScene(scenes[i]);
      }
      size[0] = canvas.getPreferredSize();
    });
    return size[0];
  }

  /** A scene which gets smaller leaves the canvas as large as it was. */
  @Test
  void staysAsLargeWhenTheDiagramShrinks() throws Exception {
    Dimension big = sizeAfter(sceneOf(800, 600));

    Dimension afterShrinking = sizeAfter(sceneOf(800, 600), sceneOf(300, 200));

    assertEquals(big, afterShrinking);
  }

  /** A scene which gets larger makes the canvas larger, and a smaller one after it does not take that back. */
  @Test
  void growsWithTheDiagram() throws Exception {
    Dimension small = sizeAfter(sceneOf(300, 200));
    Dimension big = sizeAfter(sceneOf(800, 600));

    Dimension grown = sizeAfter(sceneOf(300, 200), sceneOf(800, 600), sceneOf(500, 400));

    assertTrue(big.width > small.width && big.height > small.height);
    assertEquals(big, grown);
  }

  /** Width and height are kept apart: a diagram which gets lower but wider only keeps the old height. */
  @Test
  void widthAndHeightAreKeptApart() throws Exception {
    Dimension tall = sizeAfter(sceneOf(300, 600));
    Dimension wide = sizeAfter(sceneOf(800, 200));

    Dimension both = sizeAfter(sceneOf(300, 600), sceneOf(800, 200));

    assertEquals(wide.width, both.width);
    assertEquals(tall.height, both.height);
  }
}
