package classman.diagram.common.editor;

import java.awt.Point;
import java.util.List;

/** What a diagram editor panel does for the application which embeds it in its main window, whatever the form of the
 * diagram: it shows the zoom and the visible part as they were saved, and shows again what its host holds when
 * something outside of the editor has changed it. */
public interface EmbeddedDiagramEditor {
  /** @return the zoom and the part of the diagram which is in view */
  EditorViewPort viewPort();

  /** Zooms and scrolls as the view port says. */
  void showViewPort(EditorViewPort viewPort);

  /** Shows what the host holds now, after something outside of the editor has changed it. Nothing happens if the
   * editor has that already. */
  void reloadFromHost();

  /** Draws the diagram anew from what the host holds, though its source is the same, because what the host knows about
   * the look of its stereotypes has changed. What is being typed is dropped. */
  void redrawFromHost();

  /** Puts a link to each of the diagrams into the diagram at the point on the screen, and selects it there, if the
   * editor can hold links.
   * @return whether the point is on the visible part of the diagram, so that the links are in; false for an editor which
   * has no links */
  default boolean dropDiagrams(List<HostDiagram> diagrams, Point screenPoint) {
    return false;
  }
}
