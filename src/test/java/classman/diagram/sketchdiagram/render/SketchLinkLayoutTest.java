package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.all;
import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Links in a sketch diagram: icon and name at the place of the source, in the order of the source, and a shape which
 * lines can be glued to. With 10 pixels a character, the link "Maske" is 58 x 62 pixels. */
class SketchLinkLayoutTest {
  private static final String BOX = "box (b1b1b1b1) at(10, 10) size(100, 50) \"Box\"\n";
  private static final String LINK = "link (c1c1c1c1) at(300, 10) <<sketchdiagram>> \"classman://#dddddddd,Maske\"\n";
  private static final double DELTA = 0.001;

  /** The link stands where its place says, with the size which icon and name make. */
  @Test
  void standsAtItsPlace() throws SketchDiagramParseException {
    SketchDiagramLayout layout = layout(BOX + LINK);

    LinkArea area = layout.links.get(0);
    assertEquals(300, area.frame.x, DELTA);
    assertEquals(10, area.frame.y, DELTA);
    assertEquals(58, area.frame.width, DELTA);
    assertEquals(62, area.frame.height, DELTA);
    assertEquals(1, all(layout.scene, SceneVectorImage.class).size());
    assertEquals(1, all(layout.scene, SceneText.class).stream().filter(text -> "Maske".equals(text.text)).count());
  }

  /** The scene tells where the links are, so that whoever shows only the picture can make them clickable. */
  @Test
  void sceneKnowsTheLinks() throws SketchDiagramParseException {
    SketchDiagramLayout layout = layout(BOX + LINK);

    assertEquals(layout.links, layout.scene.linkAreas);
    assertEquals("dddddddd", layout.scene.linkAreas.get(0).link.targetDiagramId());
  }

  /** The area of the scene covers a link which lies away from everything else. */
  @Test
  void sceneCoversLink() throws SketchDiagramParseException {
    SketchDiagramLayout layout = layout(BOX + "link at(500, 400) \"http://example.org\" \"Example\"");

    assertEquals(500 + 78, layout.scene.x + layout.scene.width, DELTA);
    assertEquals(400 + 62, layout.scene.y + layout.scene.height, DELTA);
  }

  /** The elements are drawn in the order of the source: a box after the link is on top of it. */
  @Test
  void drawnInOrderOfSource() throws SketchDiagramParseException {
    SketchDiagramLayout layout = layout(LINK + "box at(300, 10) size(60, 60) \"Top\"");

    int linkIcon = layout.scene.elements.indexOf(all(layout.scene, SceneVectorImage.class).get(0));
    int topText = layout.scene.elements.indexOf(all(layout.scene, SceneText.class).stream()
      .filter(text -> "Top".equals(text.text)).findFirst().orElseThrow());
    assertTrue(linkIcon < topText);
  }

  /** A line glued to the middle of a link ends at the shape of the icon and the name, on the way to the middle. Where the
   * name is wider than the icon and the line comes at the height of the icon, that is the side of the icon. */
  @Test
  void lineGluedToLink() throws SketchDiagramParseException {
    SketchDiagramLayout layout = layout(BOX + LINK + "line from b1b1b1b1 to c1c1c1c1");

    LinkArea link = layout.links.get(0);
    Point2D.Double end = layout.lines.get(0).path.get(1);
    assertEquals(link.hull.get(0).x, end.x, DELTA);
    assertTrue(end.y >= link.frame.y && end.y <= link.frame.getMaxY());
  }

  /** A line glued at a percent of the circumference of a link stands there. */
  @Test
  void lineGluedAtPercentOfLink() throws SketchDiagramParseException {
    SketchDiagramLayout layout = layout(BOX + LINK + "line from b1b1b1b1@50% to c1c1c1c1@0%");

    Rectangle2D.Double frame = layout.links.get(0).frame;
    Point2D.Double end = layout.lines.get(0).path.get(1);
    assertEquals(frame.getCenterX(), end.x, DELTA);
    assertEquals(frame.y, end.y, DELTA);
  }

  /** A link without an ID can't be glued to. */
  @Test
  void lineGluedToUnknownIdIsAnError() {
    assertThrows(IllegalArgumentException.class, () -> layout(BOX + "link at(300, 10) \"http://example.org\"\n"
      + "line from b1b1b1b1 to c1c1c1c1"));
  }
}
