package classman.diagram.common.editor;

import classman.diagram.common.render.Scene;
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

  /** The zoom is set and read in whole percent, and stays between the least and the largest one. */
  @Test
  void zoomIsSetInPercentWithinLimits() throws Exception {
    int[] percents = new int[3];
    SwingUtilities.invokeAndWait(() -> {
      DiagramCanvas canvas = new DiagramCanvas(sceneOf(800, 600));
      canvas.setZoomPercent(150);
      percents[0] = canvas.zoomPercent();
      canvas.setZoomPercent(1000);
      percents[1] = canvas.zoomPercent();
      canvas.setZoomPercent(1);
      percents[2] = canvas.zoomPercent();
      canvas.setZoomPercent(100);
    });

    assertEquals(150, percents[0]);
    assertEquals(400, percents[1]);
    assertEquals(25, percents[2]);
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

  /** A scene which reaches above the origin (a note over the heads of the lifelines) makes the canvas reach further up:
   * the point at its top is above the old one, and the canvas is higher by the same amount. */
  @Test
  void growsUpwardsForWhatIsPutAboveIt() throws Exception {
    Object[] result = new Object[2];
    SwingUtilities.invokeAndWait(() -> {
      DiagramCanvas canvas = new DiagramCanvas(sceneOf(800, 600));
      canvas.growBeyondOrigin();
      double topBefore = canvas.toDiagram(new java.awt.Point(0, 0)).getY();
      int heightBefore = canvas.getPreferredSize().height;
      canvas.setScene(new Scene(List.of(), 0, -300, 800, 900));
      result[0] = canvas.toDiagram(new java.awt.Point(0, 0)).getY() - topBefore;
      result[1] = canvas.getPreferredSize().height - heightBefore;
    });

    assertTrue((double) result[0] < -100, "The top moved up: " + result[0]);
    assertEquals(-(double) result[0], (int) result[1], 1);
  }

  /** In a scroll pane the visible part moves along, so that what the user sees stays where it is on the screen. */
  @Test
  void viewStaysStillWhenTheCanvasGrowsUpwards() throws Exception {
    double[] shown = new double[2];
    SwingUtilities.invokeAndWait(() -> {
      DiagramCanvas canvas = new DiagramCanvas(sceneOf(800, 2000));
      canvas.growBeyondOrigin();
      javax.swing.JScrollPane pane = new javax.swing.JScrollPane(canvas);
      pane.setSize(300, 300);
      pane.validate();
      pane.getViewport().setViewPosition(new java.awt.Point(0, 400));
      shown[0] = canvas.toDiagram(pane.getViewport().getViewPosition()).getY();

      canvas.setScene(new Scene(List.of(), 0, -300, 800, 2300));

      shown[1] = canvas.toDiagram(pane.getViewport().getViewPosition()).getY();
    });

    assertEquals(shown[0], shown[1], 1);
  }
}
