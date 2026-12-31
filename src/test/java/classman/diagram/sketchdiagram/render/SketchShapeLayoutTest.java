package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.LinePattern;
import classman.diagram.common.render.SceneEllipse;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.common.render.SceneText;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.VectorImage;
import classman.diagram.common.render.TextAnchor;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.common.render.shape.ShapeStyle;
import org.junit.jupiter.api.Test;

import java.awt.geom.Rectangle2D;

import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.all;
import static classman.diagram.sketchdiagram.render.SketchLayoutTestSupport.layout;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** With 10 pixels a character and 20 a line, a box pads its text by 6 and 4: one line makes a box 28 high. */
class SketchShapeLayoutTest {
  private static final double DELTA = 0.01;

  /** The width stays, the height is the one of the text. */
  @Test
  void boxHeightFromText() throws Exception {
    ShapeLayout box = layout("box at(10, 20) width=100 \"Hi\"").shapes.get(0);

    assertEquals(10, box.frame.x);
    assertEquals(20, box.frame.y);
    assertEquals(100, box.frame.width);
    assertEquals(28, box.frame.height);
  }

  /** A text which doesn't fit into a line is wrapped at blanks, each line makes the box higher. */
  @Test
  void wrappedTextGrowsBox() throws Exception {
    SketchDiagramLayout layout = layout("box at(0, 0) width=100 \"aaaa bbbb cccc\"");

    assertEquals(3, all(layout.scene, SceneText.class).size());
    assertEquals(3 * 20 + 8, layout.shapes.get(0).frame.height);
  }

  /** A fixed line break in the text makes a line of its own. */
  @Test
  void fixedLineBreak() throws Exception {
    ShapeLayout box = layout("box at(0, 0) width=100 \"a\\nb\"").shapes.get(0);

    assertEquals(2 * 20 + 8, box.frame.height);
  }

  /** The size is a minimum: a higher box stays as high as it is, a lower one grows to its text. */
  @Test
  void sizeIsMinimum() throws Exception {
    assertEquals(60, layout("box at(0, 0) size(100, 60) \"Hi\"").shapes.get(0).frame.height);
    assertEquals(28, layout("box at(0, 0) size(100, 10) \"Hi\"").shapes.get(0).frame.height);
  }

  /** A box without text is as high as one with a short text, so it can be seen and picked. */
  @Test
  void emptyBoxHasLineHeight() throws Exception {
    assertEquals(28, layout("box at(0, 0) width=100").shapes.get(0).frame.height);
  }

  /** A shape without text but with a size is as small as the size says, which a small circle needs; with a text it still
   * holds its text. */
  @Test
  void emptyShapeKeepsItsSize() throws Exception {
    assertEquals(8, layout("ellipse at(0, 0) size(8, 8)").shapes.get(0).frame.height);
    assertEquals(8, layout("box at(0, 0) size(8, 8)").shapes.get(0).frame.height);
    assertEquals(28, layout("box at(0, 0) size(8, 8) \"x\"").shapes.get(0).frame.height);
  }

  /** A box centers its text in both directions. */
  @Test
  void boxCentersByDefault() throws Exception {
    SceneText text = all(layout("box at(0, 0) size(100, 60) \"Hi\"").scene, SceneText.class).get(0);

    assertEquals(TextAnchor.MIDDLE, text.anchor);
    assertEquals(50, text.x);
    assertEquals(4 + 16 + 15, text.y);
  }

  /** The alignment puts the text to the sides of its area; vertically only a box which is higher than its text can. */
  @Test
  void alignment() throws Exception {
    SceneText bottomLeft = all(layout("box at(0, 0) size(100, 60) align(left, bottom) \"Hi\"").scene,
      SceneText.class).get(0);
    SceneText topRight = all(layout("box at(0, 0) size(100, 60) align(right, top) \"Hi\"").scene,
      SceneText.class).get(0);

    assertEquals(TextAnchor.START, bottomLeft.anchor);
    assertEquals(6, bottomLeft.x);
    assertEquals(4 + 32 + 15, bottomLeft.y);
    assertEquals(TextAnchor.END, topRight.anchor);
    assertEquals(94, topRight.x);
    assertEquals(4 + 15, topRight.y);
  }

  /** A text field starts its text at the top left corner, padded by two pixels, and draws nothing else. */
  @Test
  void textFieldTopLeft() throws Exception {
    SketchDiagramLayout layout = layout("text at(0, 0) width=100 \"Hi\"");
    SceneText text = all(layout.scene, SceneText.class).get(0);

    assertEquals(24, layout.shapes.get(0).frame.height);
    assertEquals(TextAnchor.START, text.anchor);
    assertEquals(2, text.x);
    assertEquals(2 + 15, text.y);
    assertEquals(1, layout.scene.elements.size());
  }

  /** A text field with a fill is a filled rectangle without outline. */
  @Test
  void textFieldFill() throws Exception {
    SceneRectangle background = all(layout("text at(0, 0) width=100 style(fill=\"#ffff00\") \"Hi\"").scene,
      SceneRectangle.class).get(0);

    assertEquals("#ffff00", background.fill);
    assertNull(background.stroke);
  }

  /** The text of an ellipse lies in the rectangle which fits into it, so the ellipse is higher than a box. */
  @Test
  void ellipseTextInInscribedRectangle() throws Exception {
    SketchDiagramLayout layout = layout("ellipse at(0, 0) width=100 \"Hi\"");
    SceneText text = all(layout.scene, SceneText.class).get(0);

    assertEquals((20 + 4) / Math.sqrt(0.5), layout.shapes.get(0).frame.height, DELTA);
    assertEquals(50, text.x, DELTA);
    assertEquals(layout.shapes.get(0).frame.getCenterY() - 10 + 15, text.y, DELTA);
    assertEquals(1, all(layout.scene, SceneEllipse.class).size());
  }

  /** A box and an ellipse have a white background and a black outline unless the style says otherwise. */
  @Test
  void standardAndOwnColors() throws Exception {
    SceneRectangle plain = all(layout("box at(0, 0) width=50").scene, SceneRectangle.class).get(0);
    SceneEllipse own = all(layout("ellipse at(0, 0) width=50 style(fill=\"#ff0000\", linecolor=\"#00ff00\")").scene,
      SceneEllipse.class).get(0);

    assertEquals("#ffffff", plain.fill);
    assertEquals("#000000", plain.stroke);
    assertEquals(1, plain.strokeWidth);
    assertEquals("#ff0000", own.fill);
    assertEquals("#00ff00", own.stroke);
  }

  /** The radius, the width and the pattern of the outline reach the scene. */
  @Test
  void outlineLook() throws Exception {
    SceneRectangle box = all(layout("box at(0, 0) width=50 radius=7 line(width=3, dotted)").scene,
      SceneRectangle.class).get(0);
    SceneEllipse ellipse = all(layout("ellipse at(0, 0) width=50 line(dashed)").scene, SceneEllipse.class).get(0);

    assertEquals(7, box.cornerRadius);
    assertEquals(3, box.strokeWidth);
    assertEquals(LinePattern.DOTTED, box.pattern);
    assertEquals(LinePattern.DASHED, ellipse.pattern);
  }

  /** Bold and italic apply to the text, the font size to the measures. */
  @Test
  void textLook() throws Exception {
    SketchDiagramLayout layout = layout("box at(0, 0) width=100 bold italic style(fontsize=18, textcolor=\"#0000ff\") \"Hi\"");
    SceneText text = all(layout.scene, SceneText.class).get(0);

    assertTrue(text.bold);
    assertTrue(text.font.italic);
    assertEquals(18, text.font.size);
    assertEquals("#0000ff", text.fill);
    assertEquals(30, text.width, DELTA);
    assertEquals(30 + 8, layout.shapes.get(0).frame.height, DELTA);
  }

  /** An icon which keeps part of its colors is painted that pale; a removed one is paler by the share which removing takes. */
  @Test
  void iconOpacity() throws Exception {
    VectorImage image = VectorImage.of("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 10 10\"><rect width=\"10\" height=\"10\"/></svg>");
    StereotypeResolver host = name -> new StereotypeLook("", image);

    assertEquals(1.0, all(layout("icon at(0, 0) size(16, 16) \"a\"", host).scene, SceneVectorImage.class).get(0).opacity);
    assertEquals(0.4, all(layout("icon at(0, 0) size(16, 16) opacity=40 \"a\"", host).scene, SceneVectorImage.class)
      .get(0).opacity, 1e-9);
    assertEquals(0.5 * ShapeStyle.REMOVED_ICON_OPACITY, all(layout(
      "icon change(removed, yellow) at(0, 0) size(16, 16) opacity=50 \"a\"", host).scene, SceneVectorImage.class)
      .get(0).opacity, 1e-9);
  }

  /** An icon shows the icon of the configuration it names, in its rectangle; a name the host doesn't know, or a
   * configuration without an icon, shows the icon which says so. */
  @Test
  void iconShowsIconOfConfiguration() throws Exception {
    VectorImage image = VectorImage.of("<svg xmlns=\"http://www.w3.org/2000/svg\" viewBox=\"0 0 10 10\"><rect width=\"10\""
      + " height=\"10\"/></svg>");
    StereotypeResolver host = name -> "calendar".equals(name) ? new StereotypeLook("", image)
      : "labelonly".equals(name) ? new StereotypeLook("x", null) : null;

    SceneVectorImage known = all(layout("icon at(10, 20) size(16, 12) \"calendar\"", host).scene,
      SceneVectorImage.class).get(0);
    SceneVectorImage unknown = all(layout("icon at(0, 0) size(16, 12) \"nothing\"", host).scene,
      SceneVectorImage.class).get(0);
    SceneVectorImage withoutIcon = all(layout("icon at(0, 0) size(16, 12) \"labelonly\"", host).scene,
      SceneVectorImage.class).get(0);

    assertSame(image, known.image);
    assertEquals(10, known.x, DELTA);
    assertEquals(20, known.y, DELTA);
    assertEquals(16, known.width, DELTA);
    assertEquals(12, known.height, DELTA);
    assertNotSame(image, unknown.image);
    assertNotSame(image, withoutIcon.image);
  }

  /** A sketchy box is drawn with lines which are a little crooked instead of a rectangle, and keeps its look when it
   * is moved. */
  @Test
  void sketchyBoxIsDrawnByHand() throws Exception {
    SketchDiagramLayout clean = layout("box at(10, 20) size(100, 60)");
    SketchDiagramLayout sketchy = layout("box at(10, 20) size(100, 60) line(sketchy)");
    SketchDiagramLayout moved = layout("box at(110, 20) size(100, 60) line(sketchy)");

    assertEquals(1, all(clean.scene, SceneRectangle.class).size());
    assertTrue(all(sketchy.scene, SceneRectangle.class).isEmpty());
    ScenePolyline outline = all(sketchy.scene, ScenePolyline.class).get(0);
    ScenePolyline outlineMoved = all(moved.scene, ScenePolyline.class).get(0);
    assertEquals(outline.xs.length, outlineMoved.xs.length);
    for (int index = 0; index < outline.xs.length; index++) {
      assertEquals(outline.xs[index] + 100, outlineMoved.xs[index], DELTA);
      assertEquals(outline.ys[index], outlineMoved.ys[index], DELTA);
    }
  }

  /** The hand-drawn look follows the ID: equal shapes with different IDs are drawn differently, the same ID gives the same
   * look every time and wherever the shape stands. */
  @Test
  void sketchyLookFollowsId() throws Exception {
    ScenePolyline first = outlineOf("box (b1b1b1b1) at(0, 0) size(100, 60) line(sketchy)");
    ScenePolyline other = outlineOf("box (b2b2b2b2) at(0, 0) size(100, 60) line(sketchy)");
    ScenePolyline again = outlineOf("box (b1b1b1b1) at(0, 0) size(100, 60) line(sketchy)");
    ScenePolyline moved = outlineOf("box (b1b1b1b1) at(50, 30) size(100, 60) line(sketchy)");

    assertTrue(java.util.Arrays.equals(first.xs, again.xs));
    assertFalse(java.util.Arrays.equals(first.xs, other.xs) && java.util.Arrays.equals(first.ys, other.ys));
    for (int index = 0; index < first.xs.length; index++) {
      assertEquals(first.xs[index] + 50, moved.xs[index], DELTA);
      assertEquals(first.ys[index] + 30, moved.ys[index], DELTA);
    }
  }

  private ScenePolyline outlineOf(String element) throws Exception {
    return all(layout(element).scene, ScenePolyline.class).get(0);
  }

  /** The same shape is drawn the same way every time, and the hand misses its place by a pixel or two only. */
  @Test
  void sketchyLookIsSteady() throws Exception {
    ScenePolyline first = all(layout("ellipse at(0, 0) size(80, 40) line(sketchy)").scene, ScenePolyline.class).get(0);
    ScenePolyline second = all(layout("ellipse at(0, 0) size(80, 40) line(sketchy)").scene, ScenePolyline.class).get(0);

    assertTrue(java.util.Arrays.equals(first.xs, second.xs));
    assertTrue(java.util.Arrays.equals(first.ys, second.ys));
    Rectangle2D.Double bounds = first.bounds();
    assertTrue(bounds.x > -4 && bounds.y > -4 && bounds.x + bounds.width < 84 && bounds.y + bounds.height < 44);
  }
}
