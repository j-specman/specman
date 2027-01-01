package classman.diagram.classdiagram.render;

import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.SceneVectorImage;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;

import static classman.diagram.classdiagram.render.SceneTestHelper.all;
import static classman.diagram.classdiagram.render.SceneTestHelper.layout;
import static classman.diagram.classdiagram.render.SceneTestHelper.textNamed;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Links in a class diagram: icon and name at the place of the source, above the free boxes, a start of anchor lines.
 * With 10 pixels a character, the link "Kunden" is 68 x 62 pixels. */
class ClassLinkLayoutTest {
  private static final String CLASS = "class A (aaaaaaaa) at(60, 60) width=100\n";
  private static final String LINK = "link (c1c1c1c1) at(300, 60) <<classdiagram>> \"classman://#bbbbbbbb,Kunden\"\n";
  private static final double DELTA = 0.001;

  private static boolean isOnBorder(Rectangle2D.Double frame, double x, double y) {
    boolean onVerticalSide = (Math.abs(x - frame.x) < DELTA || Math.abs(x - frame.getMaxX()) < DELTA)
      && y >= frame.y - DELTA && y <= frame.getMaxY() + DELTA;
    boolean onHorizontalSide = (Math.abs(y - frame.y) < DELTA || Math.abs(y - frame.getMaxY()) < DELTA)
      && x >= frame.x - DELTA && x <= frame.getMaxX() + DELTA;
    return onVerticalSide || onHorizontalSide;
  }

  /** The link stands where its place says, with the size which icon and name make. */
  @Test
  void standsAtItsPlace() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + LINK);

    LinkArea area = scene.linkAreas.get(0);
    assertEquals(300, area.frame.x, DELTA);
    assertEquals(60, area.frame.y, DELTA);
    assertEquals(68, area.frame.width, DELTA);
    assertEquals(62, area.frame.height, DELTA);
    assertEquals("c1c1c1c1", area.link.id);
  }

  /** The icon and the name are in the scene. */
  @Test
  void drawsIconAndName() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(LINK);

    assertEquals(1, all(scene, SceneVectorImage.class).size());
    assertEquals(334, textNamed(scene, "Kunden").x, DELTA);
  }

  /** A link is no box of the diagram: the boxes are the classes and notes. */
  @Test
  void linkIsNoElementArea() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + LINK);

    assertEquals(1, scene.elementAreas.size());
  }

  /** The area of the scene covers a link which lies away from everything else. */
  @Test
  void sceneCoversLink() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + "link at(500, 400) \"http://example.org\" \"Example\"");

    assertEquals(500 + 78, scene.x + scene.width, DELTA);
    assertEquals(400 + 62, scene.y + scene.height, DELTA);
  }

  /** A link is drawn above the free boxes and above the classes which stand before it in the source. */
  @Test
  void aboveFreeBoxes() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout("box at(0, 0) size(500, 300) \"Billing\"\n" + CLASS + LINK);

    int boxText = scene.elements.indexOf(textNamed(scene, "Billing"));
    int linkText = scene.elements.indexOf(textNamed(scene, "Kunden"));
    assertTrue(boxText < linkText);
  }

  /** An anchor line from a link starts at the shape of what the link shows, and leads to its class. */
  @Test
  void anchorLineStartsAtLinkShape() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + LINK + "anchor c1c1c1c1 -- aaaaaaaa");

    SceneAttachLine line = scene.attachLines.get(0);
    LinkArea area = scene.linkAreas.get(0);
    assertSame(area.link, line.startElement);
    assertTrue(area.hull.stream().anyMatch(part -> isOnBorder(part, line.line.xs[0], line.line.ys[0])),
      "start " + line.line.xs[0] + ", " + line.line.ys[0] + " is not on the shape " + area.hull);
  }

  /** Where the name is wider than the icon, an anchor line from the side ends at the icon and not at the side of the
   * wide frame, which has nothing to show there. */
  @Test
  void anchorLineFromTheSideEndsAtTheIcon() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + "link (c1c1c1c1) at(300, 60) <<classdiagram>> "
      + "\"classman://#bbbbbbbb,Kundenverwalt\"\nanchor c1c1c1c1 -- aaaaaaaa");

    Rectangle2D.Double frame = scene.linkAreas.get(0).frame;
    double iconLeft = frame.getCenterX() - DiagramStyle.LINK_ICON_SIZE / 2 - DiagramStyle.LINK_PADDING / 2;
    double startX = scene.attachLines.get(0).line.xs[0];
    assertEquals(iconLeft, startX, 0.5);
    assertTrue(startX > frame.x + DiagramStyle.LINK_PADDING);
  }

  /** A link has no fixed start: where a line leaves the link is always worked out, as the small icon offers no sides to
   * fix it on. A start in the source text is ignored. */
  @Test
  void fixedStartOfALinkIsIgnored() throws ClassDiagramParseException {
    String link = "link (c1c1c1c1) at(300, 60) <<classdiagram>> \"classman://#bbbbbbbb,Kundenverwalt\"\n";
    ClassDiagramScene computed = layout(CLASS + link + "anchor c1c1c1c1 -- aaaaaaaa");
    ClassDiagramScene fixed = layout(CLASS + link + "anchor c1c1c1c1 -- aaaaaaaa route c1c1c1c1.top@5");

    assertEquals(computed.attachLines.get(0).line.xs[0], fixed.attachLines.get(0).line.xs[0], DELTA);
    assertEquals(computed.attachLines.get(0).line.ys[0], fixed.attachLines.get(0).line.ys[0], DELTA);
  }

  /** An anchor line which starts at an ID which neither a note, a class nor a link has, is an error. */
  @Test
  void unknownAnchorStartIsAnError() {
    assertThrows(IllegalArgumentException.class, () -> layout(CLASS + LINK + "anchor d1d1d1d1 -- aaaaaaaa"));
  }

  /** The text of the name is no text which the user can change in place. */
  @Test
  void nameIsNoTextArea() throws ClassDiagramParseException {
    ClassDiagramScene scene = layout(CLASS + LINK);

    assertTrue(scene.textAreas.stream().noneMatch(area -> area.element == scene.linkAreas.get(0).link));
  }
}
