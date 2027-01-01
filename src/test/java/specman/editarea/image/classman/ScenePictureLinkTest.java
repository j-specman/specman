package specman.editarea.image.classman;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.Scene;
import org.junit.jupiter.api.Test;
import specman.editarea.image.PictureLink;

import java.awt.geom.Rectangle2D;
import java.util.List;

import static classman.diagram.common.render.DiagramStyle.SVG_MARGIN;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The picture of a diagram tells which diagram the link under a point of the picture leads to. The point is in pixels
 * of the picture at its natural size, which starts a margin before the scene. */
class ScenePictureLinkTest {
  private static final double ICON_X = 100;
  private static final double ICON_Y = 50;
  private static final LinkModel_V001 TO_DIAGRAM = new LinkModel_V001(60, 50, "classman://#dddddddd,Bestellung");
  private static final LinkModel_V001 TO_WEB = new LinkModel_V001(300, 50, "http://example.org");

  private static LinkArea areaAt(LinkModel_V001 link, double x, double y) {
    Rectangle2D.Double icon = new Rectangle2D.Double(x + 40, y, 32, 32);
    Rectangle2D.Double name = new Rectangle2D.Double(x, y + 34, 112, 20);
    return new LinkArea(link, new Rectangle2D.Double(x, y, 112, 62), List.of(icon, name));
  }

  private static ScenePicture picture() {
    Scene scene = new Scene(List.of(), List.of(areaAt(TO_DIAGRAM, 60, 50), areaAt(TO_WEB, 300, 50)), 0, 0, 500, 300);
    return new ScenePicture(scene);
  }

  private static double inPicture(double sceneCoordinate) {
    return sceneCoordinate + SVG_MARGIN;
  }

  /** The icon of a link to a diagram leads to the ID of the diagram. */
  @Test
  void iconLeadsToTargetDiagram() {
    PictureLink link = picture().linkAt(inPicture(ICON_X + 5), inPicture(ICON_Y + 5));

    assertEquals("dddddddd", link.diagramId());
    assertEquals("Bestellung", link.diagramName());
  }

  /** The name below the icon is part of the link. */
  @Test
  void nameLeadsToTargetDiagram() {
    assertEquals("dddddddd", picture().linkAt(inPicture(70), inPicture(90)).diagramId());
  }

  /** The corner of the frame beside the icon is no part of what can be seen of the link. */
  @Test
  void emptyCornerOfFrameLeadsNowhere() {
    assertNull(picture().linkAt(inPicture(62), inPicture(52)));
  }

  /** A link to anything else than a diagram of the model leads nowhere, for now. */
  @Test
  void linkToWebLeadsNowhere() {
    assertNull(picture().linkAt(inPicture(300 + 45), inPicture(55)));
  }

  /** Where there is no link, or outside the picture, nothing is led to. */
  @Test
  void pointWithoutLinkLeadsNowhere() {
    assertNull(picture().linkAt(inPicture(400), inPicture(250)));
    assertNull(picture().linkAt(-5, -5));
  }
}
