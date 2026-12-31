package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A box or an ellipse whose fill and line are transparent is nothing but its text, so it goes away like a text field
 * when its text is deleted. */
class SketchVanishingShapeTest {
  private static final String TRANSPARENT = "style(fill=\"#00000000\", linecolor=\"#00000000\")";

  private RecordingSketchEditorHost host;
  private SketchDiagramEditing editing;

  private void open(String shape) throws Exception {
    String source = "sketchdiagram (a1b2c3d4) {\n    " + shape + "\n}";
    host = new RecordingSketchEditorHost(source);
    editing = new SketchDiagramEditing(source, host, new Random(1));
  }

  private AbstractShapeModel_V001 shapeAt(double x, double y) {
    return editing.shapeAt(new Point2D.Double(x, y));
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  @Test
  void transparentBoxGoesWithItsText() throws Exception {
    open("box (b0b0b0b1) at(0, 0) size(100, 60) " + TRANSPARENT + " \"Note\"");

    editing.setText(shapeAt(50, 30), "");

    assertFalse(lastSource().contains("b0b0b0b1"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  @Test
  void transparentEllipseGoesWithItsText() throws Exception {
    open("ellipse (e0e0e0e1) at(0, 0) size(100, 60) " + TRANSPARENT + " \"Note\"");

    editing.setText(shapeAt(50, 30), "");

    assertFalse(lastSource().contains("e0e0e0e1"), lastSource());
  }

  @Test
  void boxWithFillKeepsItself() throws Exception {
    open("box (b0b0b0b1) at(0, 0) size(100, 60) style(fill=\"#ffffff\", linecolor=\"#00000000\") \"Note\"");

    editing.setText(shapeAt(50, 30), "");

    assertTrue(lastSource().contains("b0b0b0b1"), lastSource());
  }

  @Test
  void plainBoxKeepsItself() throws Exception {
    open("box (b0b0b0b1) at(0, 0) size(100, 60) \"Note\"");

    editing.setText(shapeAt(50, 30), "");

    assertTrue(lastSource().contains("b0b0b0b1"), lastSource());
  }
}
