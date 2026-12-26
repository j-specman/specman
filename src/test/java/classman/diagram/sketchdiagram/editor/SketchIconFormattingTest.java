package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The opacity of icons: chosen for the selected icons, and painted by the format painter from icon to icon. */
class SketchIconFormattingTest {
  private static final double HIT = 4;
  private static final String SOURCE = """
      sketchdiagram {
          settings { grid=10 }
          icon (1c0c0c01) at(0, 0) size(24, 24) opacity=40 "calendar"
          icon (1c0c0c02) at(100, 0) size(24, 24) "trash"
          box (b1b1b1b1) at(200, 0) size(100, 50)
      }""";

  private RecordingSketchEditorHost host;
  private SketchDiagramEditing editing;

  private void open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    editing = new SketchDiagramEditing(source, host, new Random(1));
  }

  private void select(double x, double y) {
    editing.deselect();
    editing.press(new Point2D.Double(x, y), HIT, 6);
    editing.endDrag();
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** The opacity which all selected icons have is shown, none if they differ. */
  @Test
  void commonOpacity() throws Exception {
    open(SOURCE);
    select(10, 10);
    assertEquals(40, editing.iconFormattingOfSelection().commonOpacity());

    editing.pressWithCtrl(new Point2D.Double(110, 10), HIT);

    assertNull(editing.iconFormattingOfSelection().commonOpacity());
  }

  /** The choice goes to all selected icons in one operation; a choice which changes nothing is no operation. */
  @Test
  void opacityForSelectedIcons() throws Exception {
    open(SOURCE);
    editing.selectAllElements();

    editing.changeIconFormat(icons -> icons.setOpacity(70));

    assertEquals(1, host.reportedCount());
    assertEquals(2, lastSource().split("opacity=70", -1).length - 1, lastSource());
    assertFalse(lastSource().contains("opacity=40"), lastSource());

    editing.changeIconFormat(icons -> icons.setOpacity(70));
    assertEquals(1, host.reportedCount());
  }

  /** Full opacity is the standard, so it is not written. */
  @Test
  void fullOpacityIsNotWritten() throws Exception {
    open(SOURCE);
    select(10, 10);

    editing.changeIconFormat(icons -> icons.setOpacity(100));

    assertFalse(lastSource().contains("opacity"), lastSource());
  }

  /** A selection without icons has nothing for the icon menu. */
  @Test
  void noIconsNoIconFormatting() throws Exception {
    open(SOURCE);
    select(210, 10);

    assertTrue(editing.iconFormattingOfSelection().isEmpty());
  }

  /** The format painter takes the opacity from an icon to another one. */
  @Test
  void formatPainterPaintsOpacityOnIcon() throws Exception {
    open(SOURCE);
    select(10, 10);

    assertTrue(editing.canPickUpFormat());
    editing.toggleFormatPainter();
    editing.paintFormatAt(new Point2D.Double(110, 10), HIT);

    assertFalse(editing.isFormatPainterArmed());
    assertTrue(lastSource().contains("icon (1c0c0c02) at(100, 0) size(24, 24) opacity=40 \"trash\""), lastSource());
  }

  /** What was picked up from an icon is not for a box, and what was picked up from a box is not for an icon. */
  @Test
  void iconAndShapeLooksStayApart() throws Exception {
    open(SOURCE);
    select(10, 10);
    editing.toggleFormatPainter();
    editing.paintFormatAt(new Point2D.Double(210, 10), HIT);
    assertTrue(editing.isFormatPainterArmed());
    assertEquals(0, host.reportedCount());

    editing.disarmFormatPainter();
    select(210, 10);
    editing.toggleFormatPainter();
    editing.paintFormatAt(new Point2D.Double(10, 10), HIT);

    assertTrue(editing.isFormatPainterArmed());
    assertEquals(0, host.reportedCount());
  }
}
