package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** What the sketch editor writes while the host tracks changes: new elements are marked as added, deleted ones as
 * removed, and groups never carry a mark. */
class SketchChangeTrackingTest {
  private static final double HIT = 4;
  private static final String TWO_BOXES_AND_LINE = """
      sketchdiagram {
          settings { grid=10 }
          box (b1b1b1b1) at(0, 0) size(100, 50)
          box (b2b2b2b2) at(300, 0) size(100, 50)
          line (a0a0a0a1) from b1b1b1b1@50% to b2b2b2b2@50%
      }""";
  private static final String GROUP = """
      sketchdiagram {
          settings { grid=10 }
          group (9f9f9f9f) {
              box (b1b1b1b1) at(0, 0) size(100, 50)
              box (b2b2b2b2) at(300, 0) size(100, 50)
          }
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source, String trackedChangeSet) throws Exception {
    host = new RecordingSketchEditorHost(source);
    host.trackedChangeSet = trackedChangeSet;
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  private static int count(String text, String part) {
    return text.split(java.util.regex.Pattern.quote(part), -1).length - 1;
  }

  private void select(SketchDiagramEditing editing, double x, double y) {
    editing.deselect();
    editing.press(at(x, y), HIT, 6);
    editing.endDrag();
  }

  /** A new element carries the mark of the tracked change set, the others stay as they are. */
  @Test
  void newBoxIsMarkedAdded() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");

    editing.createBox(100, 100);

    assertEquals(1, count(lastSource(), "change("), lastSource());
    assertTrue(lastSource().matches("(?s).*box \\([0-9a-f]{8}\\) change\\(added, yellow\\) at\\(100, 100\\).*"),
        lastSource());
  }

  /** Without tracking nothing is marked. */
  @Test
  void newBoxWithoutTrackingHasNoMark() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, null);

    editing.createBox(100, 100);

    assertFalse(lastSource().contains("change("), lastSource());
  }

  /** The mark is written once, when the element appears, later operations leave it as it is. */
  @Test
  void laterOperationsKeepTheMark() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");
    editing.createBox(100, 100);

    editing.changeFormat(shapes -> shapes.setBold(true));

    assertEquals(1, count(lastSource(), "change("), lastSource());
    assertTrue(lastSource().contains("bold"), lastSource());
  }

  /** What was there before is marked as removed and stays, together with the lines glued to it. */
  @Test
  void deletedBoxIsMarkedRemoved() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");
    select(editing, 10, 10);

    editing.deleteSelected();

    assertTrue(lastSource().contains("box (b1b1b1b1) change(removed, yellow)"), lastSource());
    assertTrue(lastSource().contains("line (a0a0a0a1) change(removed, yellow)"), lastSource());
    assertTrue(lastSource().contains("box (b2b2b2b2) at(300, 0)"), lastSource());
  }

  /** What the change set added itself is gone at once, with its lines. */
  @Test
  void deletedNewBoxIsGoneAtOnce() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");
    editing.createBox(100, 100);

    editing.deleteSelected();

    assertFalse(lastSource().contains("change("), lastSource());
    assertEquals(2, count(lastSource(), "box ("), lastSource());
  }

  /** Without tracking deleting removes right away, with the glued lines. */
  @Test
  void deletedBoxWithoutTrackingIsGone() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, null);
    select(editing, 10, 10);

    editing.deleteSelected();

    assertFalse(lastSource().contains("b1b1b1b1"), lastSource());
    assertFalse(lastSource().contains("a0a0a0a1"), lastSource());
  }

  /** The members of a deleted group are marked, the group is not. */
  @Test
  void deletedGroupMarksMembersOnly() throws Exception {
    SketchDiagramEditing editing = open(GROUP, "yellow");
    select(editing, 10, 10);

    editing.deleteSelected();

    assertTrue(lastSource().contains("group (9f9f9f9f) {"), lastSource());
    assertEquals(2, count(lastSource(), "change(removed, yellow)"), lastSource());
  }

  /** Making a group is no change: the group has no mark, the members keep theirs. */
  @Test
  void groupHasNoMark() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");
    editing.createBox(100, 100);
    editing.selectAllElements();

    editing.groupSelected();

    assertTrue(lastSource().matches("(?s).*group \\([0-9a-f]{8}\\) \\{.*"), lastSource());
    assertEquals(1, count(lastSource(), "change("), lastSource());
  }

  /** A group of added elements which is deleted is gone at once, the group too. */
  @Test
  void deletedGroupOfNewElementsIsGone() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram {\n    settings { grid=10 }\n}", "yellow");
    editing.createBox(0, 0);
    editing.createBox(300, 0);
    editing.selectAllElements();
    editing.groupSelected();

    editing.deleteSelected();

    assertFalse(lastSource().contains("group"), lastSource());
    assertFalse(lastSource().contains("box"), lastSource());
  }

  /** A text field is new when it gets its text, which is when it becomes an operation. */
  @Test
  void newTextFieldIsMarkedAdded() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");
    editing.newTextField(100, 100);
    editing.completeTextField("Hint");

    assertEquals(1, count(lastSource(), "change("), lastSource());
    assertTrue(lastSource().matches("(?s).*text \\([0-9a-f]{8}\\) change\\(added, yellow\\) at\\(100, 100\\).*"),
        lastSource());
  }

  /** A pasted copy is new, the original stays as it is. */
  @Test
  void pastedCopyIsMarkedAdded() throws Exception {
    SketchDiagramEditing editing = open(TWO_BOXES_AND_LINE, "yellow");
    select(editing, 10, 10);
    String source = editing.clipOfSelection().source;

    editing.paste(source);

    assertEquals(1, count(lastSource(), "change("), lastSource());
    assertTrue(lastSource().contains("box (b1b1b1b1) at(0, 0)"), lastSource());
  }
}
