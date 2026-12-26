package classman.diagram.common.editor;

import java.awt.Point;

/** What of an editor is not part of the diagram but of the way it is looked at: the zoom and the part which is in view. */
public final class EditorViewPort {
  public final int zoomPercent;
  /** The top left corner of the part which is in view, in pixels of the zoomed canvas. */
  public final Point scrollPosition;

  public EditorViewPort(int zoomPercent, Point scrollPosition) {
    this.zoomPercent = zoomPercent;
    this.scrollPosition = new Point(scrollPosition);
  }
}
