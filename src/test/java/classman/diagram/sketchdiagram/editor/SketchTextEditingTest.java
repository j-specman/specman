package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.InlineTextField;
import classman.diagram.common.editor.InlineTextSpec;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import org.junit.jupiter.api.Test;

import java.awt.Color;
import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of boxes, ellipses and text fields in the editing of a sketch diagram, without a window. */
class SketchTextEditingTest {
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";
  private static final String SHAPES = """
      sketchdiagram {
          settings { grid=10 }
          box (b1b1b1b1) at(40, 30) size(120, 60) "Save"
          ellipse (e1e1e1e1) at(240, 30) size(80, 60)
          text (d1d1d1d1) at(40, 200) width=100 "Hint"
          line (a0a0a0a1) from d1d1d1d1 to e1e1e1e1
          group (9f9f9f9f) {
              box (b2b2b2b2) at(400, 30) size(60, 40) align(left, top) "In group"
          }
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** A box centers its text, so the field lies over the middle of the box and wraps where the diagram does. */
  @Test
  void fieldOfCenteredBoxLiesOverItsText() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    AbstractShapeModel_V001 box = editing.shapeAt(at(50, 40));

    InlineTextSpec spec = editing.textSpecOf(box);

    assertEquals("Save", spec.content);
    assertTrue(spec.centered);
    assertTrue(spec.wrapped);
    assertEquals(60, spec.textArea.getCenterY(), 5);
    assertEquals(spec.textArea.getWidth() + 2 * InlineTextField.SIDE_INSET, spec.boxArea.getWidth(), 0.001);
  }

  /** A text field starts its text at the top left, and an empty shape gets a field of one line. */
  @Test
  void fieldOfEmptyEllipseIsOneLineInItsMiddle() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    AbstractShapeModel_V001 ellipse = editing.shapeAt(at(280, 60));

    InlineTextSpec spec = editing.textSpecOf(ellipse);

    assertEquals("", spec.content);
    assertEquals(60, spec.textArea.getCenterY(), 5);
    assertFalse(editing.textSpecOf(editing.shapeAt(at(50, 210))).centered);
  }

  /** A shape with colors of its own is typed into in these colors, one without them in the usual ones. */
  @Test
  void fieldHasColorsOfShape() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(0, 0) size(100, 50) style(fill="#003366", textcolor="#ffffff") "Dark"
            box (b2b2b2b2) at(200, 0) size(100, 50) style(textcolor="#cc0000") "Red"
            box (b3b3b3b3) at(400, 0) size(100, 50) "Plain"
        }""");

    InlineTextSpec dark = editing.textSpecOf(editing.shapeAt(at(10, 10)));
    InlineTextSpec red = editing.textSpecOf(editing.shapeAt(at(210, 10)));
    InlineTextSpec plain = editing.textSpecOf(editing.shapeAt(at(410, 10)));

    assertEquals(new Color(0xFFFFFF), dark.textColor);
    assertEquals(new Color(0x003366), dark.fillColor);
    assertEquals(new Color(0xCC0000), red.textColor);
    assertNull(red.fillColor);
    assertNull(plain.textColor);
    assertNull(plain.fillColor);
  }

  /** The shape in a group is found for a double click, not the group. */
  @Test
  void shapeInGroupIsFound() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    AbstractShapeModel_V001 shape = editing.shapeAt(at(410, 40));

    assertEquals("In group", shape.text);
    assertNull(editing.shapeAt(at(600, 600)));
  }

  /** A text is one undo step. */
  @Test
  void textIsOneOperation() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    editing.setText(editing.shapeAt(at(280, 60)), "OK\nnow");

    assertTrue(lastSource().contains("\"OK\\nnow\""), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** Leaving a text as it was reports nothing. */
  @Test
  void unchangedTextIsNoOperation() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    editing.setText(editing.shapeAt(at(50, 40)), "Save");

    assertEquals(0, host.reportedCount());
  }

  /** The empty text takes the text of a box away. */
  @Test
  void emptyTextClearsBox() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    editing.setText(editing.shapeAt(at(50, 40)), "");

    assertFalse(lastSource().contains("Save"), lastSource());
    assertTrue(lastSource().contains("b1b1b1b1"), lastSource());
  }

  /** A text field without a text is nothing: it goes, and the lines glued to it. */
  @Test
  void emptyTextDeletesTextField() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    editing.setText(editing.shapeAt(at(50, 210)), "");

    assertFalse(lastSource().contains("d1d1d1d1"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** A new text field is an operation only when it gets its text. */
  @Test
  void newTextFieldBecomesOperationWithItsText() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);

    AbstractShapeModel_V001 field = editing.newTextField(47, 33);
    assertNotNull(field);
    assertEquals(0, host.reportedCount());

    editing.completeTextField("Hello");

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*text \\([0-9a-f]{8}\\) at\\(48, 32\\) width=[0-9]+ \"Hello\".*"), lastSource());
    assertTrue(lastSource().contains("grid=8"), lastSource());
  }

  /** A new text field which is dropped leaves nothing behind, not even the grid which it brought. */
  @Test
  void droppedNewTextFieldLeavesNothing() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);

    editing.newTextField(47, 33);
    editing.completeTextField("");

    assertEquals(0, host.reportedCount());
    assertNull(editing.grid());
    assertFalse(editing.hasSelection());
    editing.createBox(10, 10);
    assertTrue(lastSource().contains("grid=8"), lastSource());
  }
}
