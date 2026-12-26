package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.LinePattern_V001;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The look of lines, chosen in their style dialog or painted by the format painter, without a window. */
class SketchLineFormattingTest {
  private static final double HIT = 4;
  private static final String LINES = """
      sketchdiagram {
          box (b1b1b1b1) at(0, 200) size(100, 50)
          line (a0a0a0a1) from (0, 0) to (200, 0) arrows(end) style(linecolor="#ff0000") line(width=3, dashed)
          line (a0a0a0a2) from (0, 50) to (200, 50)
          line (a0a0a0a3) from (0, 100) via (100, 100) (100, 150) to (0, 100)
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

  private void select(SketchDiagramEditing editing, double x, double y) {
    editing.deselect();
    editing.press(at(x, y), HIT, 6);
    editing.endDrag();
  }

  /** What the user chose goes to the selected line in one operation. */
  @Test
  void dialogChoiceGivesLineItsLook() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 50);
    LineLookChoice look = new LineLookChoice();
    look.startArrowhead = Arrowhead_V001.FILLED;
    look.endArrowhead = Arrowhead_V001.HOLLOW;
    look.outline.isWidthChosen = true;
    look.outline.width = 4;
    look.outline.pattern = LinePattern_V001.DOTTED;
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.lineColor = "#00ff00";

    editing.changeLineFormat(lines -> lines.apply(new SketchLineChoice(style, look)));

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("line (a0a0a0a2) from (0, 50) to (200, 50) arrows(start=filled, end=hollow) "), lastSource());
    assertTrue(lastSource().contains("line(width=4, dotted)"), lastSource());
    assertTrue(lastSource().contains("#00ff00"), lastSource());
  }

  /** What the user did not touch stays as it is on each line, so lines which differ are not made equal. */
  @Test
  void untouchedPartsStayOnEachLine() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 0);
    editing.pressWithCtrl(at(100, 50), HIT);
    LineLookChoice look = new LineLookChoice();
    look.outline.pattern = LinePattern_V001.DOTTED;
    ElementStyleModel_V001 style = editing.lineFormattingOfSelection().first().style.copy();

    editing.changeLineFormat(lines -> lines.apply(new SketchLineChoice(style, look)));

    assertTrue(lastSource().contains("line(width=3, dotted)"), lastSource());
    assertTrue(lastSource().contains("arrows(end) style"), lastSource());
    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a2\\) from \\(0, 50\\) to \\(200, 50\\) [^\\n]*dotted.*"),
        lastSource());
    assertFalse(lastSource().matches("(?s).*line \\(a0a0a0a2\\)[^\\n]*arrows.*"), lastSource());
  }

  /** Choosing the standard width takes the width out of the source. */
  @Test
  void standardWidthIsNotWritten() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 0);
    LineLookChoice look = new LineLookChoice();
    look.outline.isWidthChosen = true;
    look.outline.width = null;
    ElementStyleModel_V001 style = editing.lineFormattingOfSelection().first().style.copy();

    editing.changeLineFormat(lines -> lines.apply(new SketchLineChoice(style, look)));

    assertFalse(lastSource().contains("width=3"), lastSource());
    assertTrue(lastSource().contains("dashed"), lastSource());
  }

  /** The size of each arrowhead is chosen with its kind, and goes to the line in the same operation. */
  @Test
  void dialogChoiceGivesArrowheadSizes() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 50);
    LineLookChoice look = new LineLookChoice();
    look.startArrowhead = Arrowhead_V001.FILLED;
    look.startArrowSize = ArrowSize_V001.SMALL;
    look.endArrowhead = Arrowhead_V001.HOLLOW;
    look.endArrowSize = ArrowSize_V001.LARGE;
    ElementStyleModel_V001 style = editing.lineFormattingOfSelection().first().style.copy();

    editing.changeLineFormat(lines -> lines.apply(new SketchLineChoice(style, look)));

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("(a0a0a0a2) from (0, 50) to (200, 50) arrows(start=filled small, end=hollow large)"),
        lastSource());
  }

  /** A size which the user did not touch stays on each line, the kind of the arrowhead too. */
  @Test
  void untouchedArrowheadSizeStays() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 0);
    LineLookChoice look = new LineLookChoice();
    look.endArrowSize = ArrowSize_V001.LARGE;
    ElementStyleModel_V001 style = editing.lineFormattingOfSelection().first().style.copy();

    editing.changeLineFormat(lines -> lines.apply(new SketchLineChoice(style, look)));

    assertTrue(lastSource().contains("(a0a0a0a1) from (0, 0) to (200, 0) arrows(end large) style"), lastSource());
  }

  /** The format painter takes the sizes of the arrowheads along. */
  @Test
  void formatPainterPaintsArrowheadSizes() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            line (a0a0a0a1) from (0, 0) to (200, 0) arrows(start=filled large, end small)
            line (a0a0a0a2) from (0, 50) to (200, 50)
        }""");
    select(editing, 100, 0);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(100, 50), HIT);

    assertTrue(lastSource().contains("(a0a0a0a2) from (0, 50) to (200, 50) arrows(start=filled large, end small)"),
        lastSource());
  }

  /** An open line has no fill, a closed one has: the fill goes only to the closed line. */
  @Test
  void fillGoesOnlyToClosedLine() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    editing.selectAllElements();
    ElementStyleModel_V001 style = new ElementStyleModel_V001();
    style.fill = "#ffe0e0";

    assertTrue(editing.lineFormattingOfSelection().styleProperties().contains(
        classman.model.v001.shared.StyleProperty_V001.FILL));
    editing.changeLineFormat(lines -> lines.apply(new SketchLineChoice(style, new LineLookChoice())));

    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a3\\)[^\\n]*fill=\"#ffe0e0\".*"), lastSource());
    assertFalse(lastSource().matches("(?s).*line \\(a0a0a0a2\\)[^\\n]*fill.*"), lastSource());
  }

  /** The format painter takes style, arrowheads, width and pattern from a line to another one. */
  @Test
  void formatPainterPaintsLineOnLine() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 0);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(100, 50), HIT);

    assertFalse(editing.isFormatPainterArmed());
    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("line (a0a0a0a2) from (0, 50) to (200, 50) arrows(end) "
        + "style(linecolor=\"#ff0000\") line(width=3, dashed)"), lastSource());
  }

  /** The background and the outline of a box go to a closed line. */
  @Test
  void boxLookIsPaintedOnClosedLine() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(300, 0) size(100, 50) style(fill="#ffe0e0", linecolor="#0000ff") line(width=3, dashed) "Save"
            line (a0a0a0a3) from (0, 100) via (100, 100) (100, 150) to (0, 100)
        }""");
    select(editing, 310, 10);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(50, 100), HIT);

    assertFalse(editing.isFormatPainterArmed());
    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a3\\)[^\\n]*fill=\"#ffe0e0\".*"), lastSource());
    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a3\\)[^\\n]*linecolor=\"#0000ff\".*"), lastSource());
    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a3\\)[^\\n]*line\\(width=3, dashed\\).*"), lastSource());
  }

  /** The background of a text field goes to a closed line. */
  @Test
  void textFieldBackgroundIsPaintedOnClosedLine() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            text (d1d1d1d1) at(300, 0) width=100 style(fill="#ffe0e0") "Hint"
            line (a0a0a0a3) from (0, 100) via (100, 100) (100, 150) to (0, 100)
        }""");
    select(editing, 310, 10);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(50, 100), HIT);

    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a3\\)[^\\n]*fill=\"#ffe0e0\".*"), lastSource());
  }

  /** An open line has no background, it takes only the color of the outline and its width and pattern. */
  @Test
  void boxLookOnOpenLineLeavesOutBackground() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(300, 0) size(100, 50) style(fill="#ffe0e0", linecolor="#0000ff") "Save"
            line (a0a0a0a2) from (0, 50) to (200, 50)
        }""");
    select(editing, 310, 10);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(100, 50), HIT);

    assertTrue(lastSource().matches("(?s).*line \\(a0a0a0a2\\)[^\\n]*linecolor=\"#0000ff\".*"), lastSource());
    assertFalse(lastSource().matches("(?s).*line \\(a0a0a0a2\\)[^\\n]*fill.*"), lastSource());
  }

  /** The color, width and pattern of a line go to a box, which keeps its text and its text properties. */
  @Test
  void lineLookIsPaintedOnBox() throws Exception {
    SketchDiagramEditing editing = open(LINES);
    select(editing, 100, 0);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(50, 225), HIT);

    assertFalse(editing.isFormatPainterArmed());
    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().matches("(?s).*box \\(b1b1b1b1\\) at\\(0, 200\\) size\\(100, 50\\)[^\\n]*"
        + "linecolor=\"#ff0000\"[^\\n]*line\\(width=3, dashed\\).*"), lastSource());
    assertFalse(lastSource().matches("(?s).*box \\(b1b1b1b1\\)[^\\n]*arrows.*"), lastSource());
  }

  /** The fill of a closed line goes to a box, and to a text field, which has no outline. */
  @Test
  void closedLineFillIsPaintedOnShapes() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            line (a0a0a0a3) from (0, 100) via (100, 100) (100, 150) to (0, 100) style(fill="#ffe0e0", linecolor="#0000ff") line(width=3)
            box (b1b1b1b1) at(300, 0) size(100, 50)
            text (d1d1d1d1) at(300, 100) width=100 "Hint"
        }""");
    select(editing, 50, 100);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(310, 10), HIT);
    select(editing, 50, 100);
    editing.toggleFormatPainter();
    editing.paintFormatAt(at(310, 105), HIT);

    assertTrue(lastSource().matches("(?s).*box \\(b1b1b1b1\\)[^\\n]*fill=\"#ffe0e0\".*"), lastSource());
    assertTrue(lastSource().matches("(?s).*text \\(d1d1d1d1\\)[^\\n]*fill=\"#ffe0e0\".*"), lastSource());
    assertFalse(lastSource().matches("(?s).*text \\(d1d1d1d1\\)[^\\n]*linecolor.*"), lastSource());
    assertFalse(lastSource().matches("(?s).*text \\(d1d1d1d1\\)[^\\n]*line\\(.*"), lastSource());
  }

  /** An open line has no fill, so a box keeps its own. */
  @Test
  void openLineLeavesFillOfBox() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            line (a0a0a0a1) from (0, 0) to (200, 0) style(linecolor="#ff0000")
            box (b1b1b1b1) at(300, 0) size(100, 50) style(fill="#00ff00")
        }""");
    select(editing, 100, 0);

    editing.toggleFormatPainter();
    editing.paintFormatAt(at(310, 10), HIT);

    assertTrue(lastSource().matches("(?s).*box \\(b1b1b1b1\\)[^\\n]*fill=\"#00ff00\".*"), lastSource());
    assertTrue(lastSource().matches("(?s).*box \\(b1b1b1b1\\)[^\\n]*linecolor=\"#ff0000\".*"), lastSource());
  }
}
