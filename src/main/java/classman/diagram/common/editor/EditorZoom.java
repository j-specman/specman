package classman.diagram.common.editor;

import java.awt.Window;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.util.function.IntConsumer;

/** The zoom of an editor window and the diagram: the canvas starts with the zoom which the diagram has stored, if it has
 * one, and the zoom is handed back to be stored when the window is left, but only if the user has changed it since. */
public final class EditorZoom {
  private final DiagramCanvas canvas;
  private final IntConsumer store;
  private int storedPercent;

  /** Zooms the canvas to the stored zoom.
   * @param storedPercent the zoom the diagram has stored, null if it has none, which leaves the canvas as it is
   * @param store keeps a zoom in the diagram, in percent */
  public EditorZoom(DiagramCanvas canvas, Integer storedPercent, IntConsumer store) {
    this.canvas = canvas;
    this.store = store;
    if (storedPercent != null) {
      canvas.setZoomPercent(storedPercent);
    }
    this.storedPercent = canvas.zoomPercent();
  }

  /** Has the zoom stored when the user closes the window with its close button. A window which is closed by the program
   * has to call {@link #remember()} itself before it is disposed. */
  public void rememberWhenClosing(Window window) {
    window.addWindowListener(new WindowAdapter() {
      @Override
      public void windowClosing(WindowEvent e) {
        remember();
      }
    });
  }

  /** Has the zoom stored if it isn't what the diagram has, or had when the window opened. */
  public void remember() {
    int percent = canvas.zoomPercent();
    if (percent != storedPercent) {
      storedPercent = percent;
      store.accept(percent);
    }
  }
}
