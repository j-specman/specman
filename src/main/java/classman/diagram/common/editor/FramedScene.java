package classman.diagram.common.editor;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.Scene;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.List;

/** A scene with the frame of an added element below it, for the previews of the style dialogs. */
public final class FramedScene {

  private FramedScene() {
  }

  /** @param frameAtOrigin the frame, which lies at the origin and is moved to the area of the element
   * @return the scene, grown by what the frame reaches out of it */
  public static Scene of(Scene laidOut, AbstractSceneElement frameAtOrigin, Rectangle2D.Double area) {
    List<AbstractSceneElement> elements = new ArrayList<>();
    elements.add(frameAtOrigin.translated(area.x, area.y));
    elements.addAll(laidOut.elements);
    double reach = DiagramStyle.FRAME_REACH;
    return new Scene(elements, laidOut.linkAreas, laidOut.x - reach, laidOut.y - reach, laidOut.width + 2 * reach,
      laidOut.height + 2 * reach);
  }
}
