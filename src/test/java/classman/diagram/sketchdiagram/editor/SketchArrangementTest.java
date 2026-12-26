package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Grouping, ungrouping and the order of elements, without a window. */
class SketchArrangementTest {
  private static final double HIT = 4;
  private static final String THREE_BOXES = """
      sketchdiagram {
          box (b0b0b0b1) at(0, 0) size(100, 60)
          box (b0b0b0b2) at(200, 0) size(100, 60)
          box (b0b0b0b3) at(400, 0) size(100, 60)
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private void select(SketchDiagramEditing editing, Point2D... points) {
    editing.press(points[0], HIT, 6);
    editing.endDrag();
    for (int index = 1; index < points.length; index++) {
      editing.pressWithCtrl(points[index], HIT);
    }
  }

  private boolean isBefore(String first, String second) {
    return lastSource().indexOf(first) < lastSource().indexOf(second);
  }

  /** The group stands where the topmost of its members stood, the members keep their order. */
  @Test
  void groupStandsWhereTopmostMemberStood() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    select(editing, at(50, 30), at(450, 30));

    assertTrue(editing.canGroup());
    editing.groupSelected();

    assertEquals(1, host.reportedCount());
    assertTrue(isBefore("b0b0b0b2", "group ("), lastSource());
    assertTrue(isBefore("group (", "b0b0b0b1"), lastSource());
    assertTrue(isBefore("b0b0b0b1", "b0b0b0b3"), lastSource());
  }

  /** The new group is the selection, so it can be moved or ungrouped at once. */
  @Test
  void groupIsSelectedAfterwards() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    select(editing, at(50, 30), at(250, 30));

    editing.groupSelected();

    assertTrue(editing.canUngroup());
    assertFalse(editing.canGroup());
  }

  /** A single element is not grouped. */
  @Test
  void singleElementIsNotGrouped() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    select(editing, at(50, 30));

    assertFalse(editing.canGroup());
    editing.groupSelected();

    assertEquals(0, host.reportedCount());
  }

  /** Ungrouping puts the members back where the group stood and selects them. */
  @Test
  void ungroupReleasesMembers() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b0b0b0b1) at(0, 0) size(100, 60)
            group (9f9f9f9f) {
                box (b0b0b0b2) at(200, 0) size(100, 60)
                box (b0b0b0b3) at(400, 0) size(100, 60)
            }
        }""");
    select(editing, at(250, 30));

    editing.ungroupSelected();

    assertFalse(lastSource().contains("group"), lastSource());
    assertTrue(isBefore("b0b0b0b1", "b0b0b0b2"), lastSource());
    assertTrue(isBefore("b0b0b0b2", "b0b0b0b3"), lastSource());
    assertTrue(editing.canGroup());
  }

  /** To back puts an element first in the source, so that it is drawn below the others. */
  @Test
  void toBackPutsElementFirst() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    select(editing, at(450, 30));

    editing.selectedToBack();

    assertTrue(isBefore("b0b0b0b3", "b0b0b0b1"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** To front puts an element last, several selected ones keep their order. */
  @Test
  void toFrontKeepsOrderOfSelection() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    select(editing, at(50, 30), at(250, 30));

    editing.selectedToFront();

    assertTrue(isBefore("b0b0b0b3", "b0b0b0b1"), lastSource());
    assertTrue(isBefore("b0b0b0b1", "b0b0b0b2"), lastSource());
  }

  /** An element which is on top already is no operation when it is brought to the front. */
  @Test
  void toFrontOnTopChangesNothing() throws Exception {
    SketchDiagramEditing editing = open(THREE_BOXES);
    select(editing, at(450, 30));

    editing.selectedToFront();

    assertEquals(0, host.reportedCount());
  }

  private static final String THREE_OVERLAPPING_AND_ONE_APART = """
      sketchdiagram {
          box (b0b0b0b1) at(0, 0) size(100, 60)
          box (b0b0b0b2) at(500, 0) size(100, 60)
          box (b0b0b0b3) at(50, 20) size(100, 60)
          box (b0b0b0b4) at(80, 30) size(100, 60)
      }""";

  /** One step forward goes over the next element which covers or is covered, not over those which are far away. */
  @Test
  void forwardStepsOverNextOverlappingElement() throws Exception {
    SketchDiagramEditing editing = open(THREE_OVERLAPPING_AND_ONE_APART);
    select(editing, at(10, 10));

    editing.selectedForward();

    assertEquals(1, host.reportedCount());
    assertTrue(isBefore("b0b0b0b2", "b0b0b0b3"), lastSource());
    assertTrue(isBefore("b0b0b0b3", "b0b0b0b1"), lastSource());
    assertTrue(isBefore("b0b0b0b1", "b0b0b0b4"), lastSource());
  }

  /** One step backward goes under the next lower element which overlaps. */
  @Test
  void backwardStepsUnderNextOverlappingElement() throws Exception {
    SketchDiagramEditing editing = open(THREE_OVERLAPPING_AND_ONE_APART);
    select(editing, at(170, 80));

    editing.selectedBackward();

    assertTrue(isBefore("b0b0b0b1", "b0b0b0b4"), lastSource());
    assertTrue(isBefore("b0b0b0b4", "b0b0b0b3"), lastSource());
  }

  /** Nothing covers the element: no operation. */
  @Test
  void forwardWithNothingAboveChangesNothing() throws Exception {
    SketchDiagramEditing editing = open(THREE_OVERLAPPING_AND_ONE_APART);
    select(editing, at(550, 30));

    editing.selectedForward();

    assertEquals(0, host.reportedCount());
  }

  /** Several selected elements each take one step and keep their order. */
  @Test
  void forwardKeepsOrderOfSelection() throws Exception {
    SketchDiagramEditing editing = open(THREE_OVERLAPPING_AND_ONE_APART);
    select(editing, at(10, 10), at(60, 25));

    editing.selectedForward();

    assertTrue(isBefore("b0b0b0b4", "b0b0b0b1"), lastSource());
    assertTrue(isBefore("b0b0b0b1", "b0b0b0b3"), lastSource());
  }
}
