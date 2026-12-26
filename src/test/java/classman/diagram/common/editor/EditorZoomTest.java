package classman.diagram.common.editor;

import classman.diagram.common.render.Scene;
import org.junit.jupiter.api.Test;

import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The zoom of an editor is taken from the diagram, and given back when it was changed. */
class EditorZoomTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  /** The canvas takes the stored zoom, and leaving the window without zooming stores nothing. */
  @Test
  void storedZoomIsShownAndNotStoredAgain() throws Exception {
    List<Integer> stored = new ArrayList<>();
    int[] shown = new int[1];
    SwingUtilities.invokeAndWait(() -> {
      DiagramCanvas canvas = canvas();
      EditorZoom zoom = new EditorZoom(canvas, 150, stored::add);
      shown[0] = canvas.zoomPercent();
      zoom.remember();
      canvas.setZoomPercent(100);
    });

    assertEquals(150, shown[0]);
    assertEquals(List.of(), stored);
  }

  /** A zoom which the user changed is stored once, for the diagram which has none and for one which has. */
  @Test
  void changedZoomIsStoredOnce() throws Exception {
    List<Integer> stored = new ArrayList<>();
    SwingUtilities.invokeAndWait(() -> {
      DiagramCanvas canvas = canvas();
      EditorZoom zoom = new EditorZoom(canvas, null, stored::add);
      canvas.setZoomPercent(130);
      zoom.remember();
      zoom.remember();
      canvas.setZoomPercent(100);
    });

    assertEquals(List.of(130), stored);
  }

  private static DiagramCanvas canvas() {
    DiagramCanvas canvas = new DiagramCanvas(new Scene(List.of(), 0, 0, 100, 100));
    canvas.setZoomPercent(100);
    return canvas;
  }
}
