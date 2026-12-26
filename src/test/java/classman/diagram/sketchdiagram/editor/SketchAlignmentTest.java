package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Aligning and distributing the selected elements, without a window. */
class SketchAlignmentTest {
  private static final String THREE_BOXES = """
      sketchdiagram {
          box (b0b0b0b1) at(0, 0) size(100, 60)
          box (b0b0b0b2) at(200, 40) size(60, 60)
          box (b0b0b0b3) at(400, 100) size(80, 40)
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** All selected elements get the left edge of the leftmost one. */
  @Test
  void leftAlignUsesLeftmostEdge() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    editing.selectAllElements();

    editing.alignSelected(SketchAlign.LEFT);

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("at(0, 40)"), lastSource());
    assertTrue(lastSource().contains("at(0, 100)"), lastSource());
  }

  /** Centered, every element has its center in the middle of the frame around all of them. */
  @Test
  void centerAlignUsesMiddleOfFrame() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    editing.selectAllElements();

    editing.alignSelected(SketchAlign.CENTER);

    assertTrue(lastSource().contains("at(190, 0)"), lastSource());
    assertTrue(lastSource().contains("at(210, 40)"), lastSource());
    assertTrue(lastSource().contains("at(200, 100)"), lastSource());
  }

  /** Bottom aligned, the bottom edges meet at the lowest one, which stays. */
  @Test
  void bottomAlignKeepsLowestElement() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    editing.selectAllElements();

    editing.alignSelected(SketchAlign.BOTTOM);

    assertTrue(lastSource().contains("at(0, 80)"), lastSource());
    assertTrue(lastSource().contains("at(200, 80)"), lastSource());
    assertTrue(lastSource().contains("at(400, 100)"), lastSource());
  }

  /** What is aligned already is no operation. */
  @Test
  void alignedAlreadyChangesNothing() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b0b0b0b1) at(0, 0) size(100, 60)
            box (b0b0b0b2) at(200, 0) size(100, 60)
        }""");
    editing.selectAllElements();

    editing.alignSelected(SketchAlign.TOP);

    assertEquals(0, host.reportedCount());
  }

  /** The gaps between the elements become equal, the outer two stay. */
  @Test
  void distributeHorizontallyEqualizesGaps() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b0b0b0b1) at(0, 0) size(100, 60)
            box (b0b0b0b2) at(120, 0) size(60, 60)
            box (b0b0b0b3) at(400, 0) size(80, 60)
        }""");
    editing.selectAllElements();

    editing.distributeSelected(true);

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("at(220, 0)"), lastSource());
    assertTrue(lastSource().contains("at(400, 0)"), lastSource());
  }

  /** The order of the source doesn't matter, the elements are taken as they stand from top to bottom. */
  @Test
  void distributeVerticallyGoesByPosition() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b0b0b0b1) at(0, 300) size(100, 60)
            box (b0b0b0b2) at(0, 0) size(100, 60)
            box (b0b0b0b3) at(0, 50) size(100, 60)
        }""");
    editing.selectAllElements();

    editing.distributeSelected(false);

    assertTrue(lastSource().contains("at(0, 150)"), lastSource());
  }

  /** Aligning needs two elements, distributing three. */
  @Test
  void needsEnoughElements() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    assertFalse(editing.canAlign());

    editing.press(new Point2D.Double(50, 30), 4, 6);
    editing.endDrag();
    assertFalse(editing.canAlign());

    editing.pressWithCtrl(new Point2D.Double(230, 70), 4);
    assertTrue(editing.canAlign());
    assertFalse(editing.canDistribute());

    editing.pressWithCtrl(new Point2D.Double(440, 120), 4);
    assertTrue(editing.canDistribute());
  }

  /** A line glued to a shape follows the shape, so it is not moved by itself and doesn't count. */
  @Test
  void gluedLineFollowsItsShapes() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b0b0b0b1) at(0, 0) size(100, 60)
            box (b0b0b0b2) at(300, 80) size(100, 60)
            line (a0a0a0a1) from b0b0b0b1 to b0b0b0b2
        }""");
    editing.selectAllElements();

    editing.alignSelected(SketchAlign.LEFT);

    assertTrue(lastSource().contains("at(0, 80)"), lastSource());
    assertTrue(lastSource().contains("from b0b0b0b1 to b0b0b0b2"), lastSource());
  }
}
