package specman.editarea.image.classman;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.LocalDiagramUrl_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneIcon;
import classman.diagram.common.render.SceneSvgWriter;
import classman.diagram.common.render.SvgFrame;
import specman.editarea.image.Picture;
import specman.editarea.image.PictureLink;

import javax.swing.Icon;
import java.awt.geom.Point2D;
import java.nio.charset.StandardCharsets;

/** A Classman diagram painted with Graphics2D. Its natural size is the one of the SVG of the scene, which the PDF
 * export places. */
class ScenePicture implements Picture {
  private final Scene scene;
  private final int width;
  private final int height;

  ScenePicture(Scene scene) {
    this.scene = scene;
    SvgFrame frame = SvgFrame.of(scene);
    this.width = (int) Math.round(frame.width);
    this.height = (int) Math.round(frame.height);
  }

  @Override
  public int width() { return width; }

  @Override
  public int height() { return height; }

  @Override
  public Icon scaledIcon(float scale) {
    return new SceneIcon(scene, Math.round(width * scale), Math.round(height * scale));
  }

  /** Written when asked for, as PDF export is rare. */
  @Override
  public byte[] svg() {
    return new SceneSvgWriter().write(scene).getBytes(StandardCharsets.UTF_8);
  }

  /** The icon and the name of a link are what leads to the diagram, not the empty corners of its frame. Of the links
   * only those to a diagram of the model lead somewhere for now. The picture starts at the frame of the SVG, which is
   * as many pixels as the scene has units. */
  @Override
  public PictureLink linkAt(double x, double y) {
    SvgFrame frame = SvgFrame.of(scene);
    Point2D inScene = new Point2D.Double(frame.x + x, frame.y + y);
    for (int index = scene.linkAreas.size() - 1; index >= 0; index--) {
      LinkArea area = scene.linkAreas.get(index);
      if (area.hull.stream().anyMatch(part -> part.contains(inScene))) {
        return linkTo(area.link);
      }
    }
    return null;
  }

  private static PictureLink linkTo(LinkModel_V001 link) {
    if (link.targetDiagramId() == null) {
      return null;
    }
    String name = LocalDiagramUrl_V001.parse(link.url).name;
    return new PictureLink(link.targetDiagramId(), name.isEmpty() ? null : name);
  }
}
