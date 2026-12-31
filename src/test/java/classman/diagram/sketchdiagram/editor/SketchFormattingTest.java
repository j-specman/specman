package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.OutlineChoice;
import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.model.v001.shape.HorizontalAlign_V001;
import classman.diagram.common.model.v001.shape.LinePattern_V001;
import classman.diagram.common.model.v001.shape.VerticalAlign_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Bold, italic, alignment, style and the format painter for the shapes of a sketch diagram, without a window. */
class SketchFormattingTest {
  private static final double HIT = 4;
  private static final String SHAPES = """
      sketchdiagram {
          settings { grid=10 }
          box (b1b1b1b1) at(40, 30) size(120, 60) bold style(fill="#ffcccc") "Save"
          ellipse (e1e1e1e1) at(240, 30) size(80, 60)
          text (d1d1d1d1) at(40, 200) width=100 "Hint"
          group (9f9f9f9f) {
              box (b2b2b2b2) at(400, 30) size(60, 40) "In group"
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

  /** Bold goes to all selected shapes, also those in a selected group, in one operation. */
  @Test
  void boldForSeveralShapesIsOneOperation() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.selectAllElements();

    editing.changeFormat(shapes -> shapes.setBold(true));

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*ellipse \\(e1e1e1e1\\) at\\(240, 30\\) size\\(80, 60\\) bold.*"), lastSource());
    assertTrue(lastSource().matches("(?s).*box \\(b2b2b2b2\\) at\\(400, 30\\) size\\(60, 40\\) bold.*"), lastSource());
  }

  /** Making a shape bold which is bold already changes nothing. */
  @Test
  void boldAgainIsNoOperation() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();

    editing.changeFormat(shapes -> shapes.setBold(true));

    assertEquals(0, host.reportedCount());
  }

  /** The alignment of the kind is not written, so choosing it again takes the word out of the source. */
  @Test
  void defaultAlignmentIsNotWritten() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();

    editing.changeFormat(shapes -> shapes.setHorizontal(HorizontalAlign_V001.CENTER));
    assertEquals(0, host.reportedCount());

    editing.changeFormat(shapes -> shapes.setHorizontal(HorizontalAlign_V001.LEFT));
    assertTrue(lastSource().contains("align(left, middle)"), lastSource());

    editing.changeFormat(shapes -> shapes.setHorizontal(HorizontalAlign_V001.CENTER));
    assertFalse(lastSource().contains("align"), lastSource());
  }

  /** A text field starts at the top left, so its alignment is written when it differs from that. */
  @Test
  void verticalAlignmentOfTextField() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.press(at(50, 210), HIT, 6);
    editing.endDrag();

    editing.changeFormat(shapes -> shapes.setVertical(VerticalAlign_V001.BOTTOM));

    assertTrue(lastSource().contains("align(left, bottom)"), lastSource());
  }

  /** The style goes to every selected shape as far as it has the parts: a text field has no line color. */
  @Test
  void styleGoesToPartsTheShapeHas() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.press(at(280, 60), HIT, 6);
    editing.endDrag();
    ElementStyleModel_V001 chosen = new ElementStyleModel_V001();
    chosen.lineColor = "#00ff00";
    chosen.textColor = "#0000ff";

    editing.changeFormat(shapes -> shapes.setStyle(chosen));
    assertTrue(lastSource().contains("style(textcolor=\"#0000ff\", linecolor=\"#00ff00\")")
        || lastSource().contains("linecolor=\"#00ff00\""), lastSource());

    editing.press(at(50, 210), HIT, 6);
    editing.endDrag();
    editing.changeFormat(shapes -> shapes.setStyle(chosen));
    assertFalse(lastSource().matches("(?s).*text \\(d1d1d1d1\\)[^\\n]*linecolor.*"), lastSource());
    assertTrue(lastSource().matches("(?s).*text \\(d1d1d1d1\\)[^\\n]*textcolor.*"), lastSource());
  }

  /** What the user chose in the style dialog goes to all shapes in one operation; bold and italic which the user left
   * alone stay as they are. */
  @Test
  void dialogChoiceKeepsUntouchedFontLook() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.selectAllElements();
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.textColor = "#0000ff";

    editing.changeFormat(shapes -> shapes.apply(new ShapeStyleChoice(style, null, true, new OutlineChoice())));

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30) size(120, 60) bold italic"), lastSource());
    assertTrue(lastSource().contains("ellipse (e1e1e1e1) at(240, 30) size(80, 60) italic"), lastSource());
  }

  /** What the shapes have in common is shown in the menu: mixed bold is not bold, equal alignment is known. */
  @Test
  void commonLookOfSelection() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.selectAllElements();

    ShapeFormatting formatting = editing.formattingOfSelection();

    assertFalse(formatting.allBold());
    assertNull(formatting.commonHorizontal());
    editing.deselect();
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();
    assertEquals(HorizontalAlign_V001.CENTER, editing.formattingOfSelection().commonHorizontal());
    assertTrue(editing.formattingOfSelection().allBold());
  }

  /** The menu selects the element under the mouse unless it is selected, and offers nothing where there is no shape. */
  @Test
  void menuSelectsElementBelowMouse() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    assertTrue(editing.selectForMenuAt(at(280, 60), HIT));
    assertNull(editing.formattingOfSelection().first().text);

    editing.deselect();
    assertFalse(editing.selectForMenuAt(at(600, 600), HIT));
  }

  /** The format painter gives bold, italic, alignment and the style, and puts itself away: one operation. */
  @Test
  void formatPainterGivesLookOfFirstShape() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();

    editing.toggleFormatPainter();
    assertTrue(editing.isFormatPainterArmed());
    editing.paintFormatAt(at(280, 60), HIT);

    assertFalse(editing.isFormatPainterArmed());
    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*ellipse \\(e1e1e1e1\\) at\\(240, 30\\) size\\(80, 60\\) bold style\\(fill=\"#ffcccc\"\\).*"),
        lastSource());
  }

  /** The width and the pattern which the user chose in the dialog go to boxes and ellipses, not to text fields, which
   * have no outline. */
  @Test
  void dialogChoiceGivesOutlineToBoxesAndEllipses() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.selectAllElements();
    OutlineChoice outline = new OutlineChoice();
    outline.isWidthChosen = true;
    outline.width = 3;
    outline.pattern = LinePattern_V001.DASHED;

    editing.changeFormat(shapes -> shapes.apply(new ShapeStyleChoice(new ElementStyleModel_V001(), null, null, outline)));

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("box (b1b1b1b1)"), lastSource());
    assertEquals(3, count(lastSource(), "line(width=3, dashed)"), lastSource());
    assertFalse(lastSource().matches("(?s).*text \\(d1d1d1d1\\)[^\\n]*line\\(.*"), lastSource());
  }

  /** The format painter takes the outline from a box to an ellipse. */
  @Test
  void formatPainterGivesOutline() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(40, 30) size(120, 60) line(width=4, dotted)
            ellipse (e1e1e1e1) at(240, 30) size(80, 60)
        }""");
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(280, 60), HIT);

    assertTrue(lastSource().matches("(?s).*ellipse \\(e1e1e1e1\\)[^\\n]*line\\(width=4, dotted\\).*"), lastSource());
  }

  /** The hand-drawn look which the user chose in the dialog goes to boxes, and the format painter takes it along. */
  @Test
  void sketchyLookByDialogAndFormatPainter() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(40, 30) size(120, 60)
            ellipse (e1e1e1e1) at(240, 30) size(80, 60)
        }""");
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();
    OutlineChoice outline = new OutlineChoice();
    outline.isSketchy = true;

    editing.changeFormat(shapes -> shapes.apply(new ShapeStyleChoice(new ElementStyleModel_V001(), null, null, outline)));
    editing.toggleFormatPainter();
    editing.paintFormatAt(at(280, 60), HIT);

    assertEquals(2, count(lastSource(), "line(sketchy)"), lastSource());
  }

  /** A shape which becomes sketchy gets an ID if it has none, since its look follows from it: equal shapes look different. */
  @Test
  void sketchyShapesGetIds() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box at(40, 30) size(120, 60)
            box at(240, 30) size(120, 60)
        }""");
    editing.selectAllElements();
    OutlineChoice outline = new OutlineChoice();
    outline.isSketchy = true;

    editing.changeFormat(shapes -> shapes.apply(new ShapeStyleChoice(new ElementStyleModel_V001(), null, null, outline)));

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*box \\(([0-9a-f]{8})\\)[^\\n]*line\\(sketchy\\).*box \\((?!\\1)[0-9a-f]{8}\\)"
        + "[^\\n]*line\\(sketchy\\).*"), lastSource());
  }

  private static int count(String text, String part) {
    return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
  }

  /** The format painter waits for a shape: a click on empty ground leaves it armed. */
  @Test
  void formatPainterStaysArmedOnEmptyGround() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);
    editing.press(at(50, 40), HIT, 6);
    editing.endDrag();
    editing.toggleFormatPainter();

    editing.paintFormatAt(at(600, 600), HIT);

    assertTrue(editing.isFormatPainterArmed());
    assertEquals(0, host.reportedCount());
  }

  /** Nothing selected, nothing to pick up. */
  @Test
  void formatPainterNeedsSelectedShape() throws Exception {
    SketchDiagramEditing editing = open(SHAPES);

    editing.toggleFormatPainter();

    assertFalse(editing.isFormatPainterArmed());
    assertFalse(editing.canPickUpFormat());
  }
}
