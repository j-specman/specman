package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.SelectionMarks;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Selecting a member of a group and working on it, without a window. */
class SketchGroupMemberSelectionTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String GROUP_AND_BOX = """
      sketchdiagram {
          group (9f9f9f01) {
              box (b0b0b0b1) at(0, 0) size(100, 60)
              box (b0b0b0b2) at(200, 0) size(100, 60)
          }
          box (b0b0b0b3) at(400, 0) size(100, 60)
      }""";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open() throws Exception {
    host = new RecordingSketchEditorHost(GROUP_AND_BOX);
    return new SketchDiagramEditing(GROUP_AND_BOX, host, new Random(1));
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  private static Point2D at(double x, double y) {
    return new Point2D.Double(x, y);
  }

  private void click(SketchDiagramEditing editing, double x, double y) {
    editing.press(at(x, y), HIT, HANDLE);
    editing.endDrag();
  }

  private String selectedId(SketchDiagramEditing editing) {
    assertNotNull(editing.selectedShape());
    return editing.selectedShape().id;
  }

  /** The first click on a member selects the group, the second one the member. */
  @Test
  void secondClickSelectsMember() throws Exception {
    SketchDiagramEditing editing = open();

    click(editing, 50, 30);
    assertEquals(null, editing.selectedShape());

    click(editing, 50, 30);
    assertEquals("b0b0b0b1", selectedId(editing));
  }

  /** Dragging a selected group moves all of it, it doesn't go in. */
  @Test
  void dragOfSelectedGroupMovesGroup() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);

    editing.press(at(50, 30), HIT, HANDLE);
    editing.dragTo(at(150, 30));
    editing.endDrag();

    assertTrue(lastSource().contains("at(100, 0)") && lastSource().contains("at(300, 0)"), lastSource());
    assertEquals(null, editing.selectedShape());
  }

  /** A selected member is dragged alone, out of the frame of its group. */
  @Test
  void dragOfMemberMovesMemberOnly() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);

    editing.press(at(50, 30), HIT, HANDLE);
    editing.dragTo(at(80, 30));
    editing.endDrag();

    assertTrue(lastSource().contains("at(30, 0)"), lastSource());
    assertTrue(lastSource().contains("at(200, 0)"), lastSource());
    assertEquals("b0b0b0b1", selectedId(editing));
  }

  /** A press on another member of the group selects that one at once. */
  @Test
  void pressOnSiblingSelectsSibling() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);

    click(editing, 250, 30);

    assertEquals("b0b0b0b2", selectedId(editing));
  }

  /** A press outside the group picks from the top level again. */
  @Test
  void pressOutsideGroupPicksTopLevel() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);

    click(editing, 450, 30);

    assertEquals("b0b0b0b3", selectedId(editing));
  }

  /** The group keeps a dashed outline while one of its members is selected, so the user sees what it belongs to. */
  @Test
  void groupStaysOutlinedAroundSelectedMember() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    assertEquals(0, editing.selectionMarks().dashedFrames.size());
    assertEquals(1, editing.selectionMarks().frames.size());

    click(editing, 50, 30);

    SelectionMarks marks = editing.selectionMarks();
    assertEquals(1, marks.dashedFrames.size());
    assertEquals(0, marks.dashedFrames.get(0).getX(), 0.001);
    assertEquals(300, marks.dashedFrames.get(0).getWidth(), 0.001);
    assertEquals(100, marks.frames.get(0).getWidth(), 0.001);
  }

  /** Members of two groups on different levels are outlined once for each group around them. */
  @Test
  void nestedGroupsAreOutlinedOnce() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);
    editing.pressWithCtrl(at(250, 30), HIT);

    assertEquals(1, editing.selectionMarks().dashedFrames.size());
  }

  /** Ctrl+press on a sibling adds it, so both can be copied together as a sketch of their own. */
  @Test
  void ctrlAddsSiblingAndCopyHasNoGroup() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);
    editing.pressWithCtrl(at(250, 30), HIT);

    SketchClip clip = editing.clipOfSelection();

    assertTrue(clip.source.contains("b0b0b0b1") && clip.source.contains("b0b0b0b2"), clip.source);
    assertFalse(clip.source.contains("group"), clip.source);
    assertFalse(clip.source.contains("b0b0b0b3"), clip.source);
  }

  /** The copy of one member is that member. */
  @Test
  void copyOfMemberHoldsMemberOnly() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 250, 30);
    click(editing, 250, 30);

    SketchClip clip = editing.clipOfSelection();

    assertTrue(clip.source.contains("b0b0b0b2"), clip.source);
    assertFalse(clip.source.contains("b0b0b0b1"), clip.source);
  }

  /** Deleting a member leaves the group with the others. */
  @Test
  void deleteMemberKeepsGroup() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);

    editing.deleteSelected();

    assertFalse(lastSource().contains("b0b0b0b1"), lastSource());
    assertTrue(lastSource().contains("group (9f9f9f01)") && lastSource().contains("b0b0b0b2"), lastSource());
  }

  /** The order of a member is the order inside its group. */
  @Test
  void toFrontOrdersInsideGroup() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);

    editing.selectedToFront();

    assertTrue(lastSource().indexOf("b0b0b0b2") < lastSource().indexOf("b0b0b0b1"), lastSource());
    assertTrue(lastSource().indexOf("b0b0b0b1") < lastSource().indexOf("b0b0b0b3"), lastSource());
  }

  /** Members of two levels together can't be grouped or ordered, but moved. */
  @Test
  void twoLevelsAreNeitherGroupedNorOrdered() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);
    editing.pressWithCtrl(at(450, 30), HIT);

    assertFalse(editing.canGroup());
    editing.selectedToFront();
    assertEquals(0, host.reportedCount());
    editing.nudgeSelected(10, 0);
    assertTrue(lastSource().contains("at(10, 0)") && lastSource().contains("at(410, 0)"), lastSource());
  }

  /** Members which are grouped together make a group in the group. */
  @Test
  void membersCanBeGrouped() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);
    editing.pressWithCtrl(at(250, 30), HIT);

    assertTrue(editing.canGroup());
    editing.groupSelected();

    assertEquals(2, lastSource().split("group \\(", -1).length - 1);
  }

  /** Ctrl+press on the group while one of its members is selected takes the member out: it moves with the group once. */
  @Test
  void groupAndItsMemberAreNotSelectedTogether() throws Exception {
    SketchDiagramEditing editing = open();
    click(editing, 50, 30);
    click(editing, 50, 30);
    editing.pressWithCtrl(at(450, 30), HIT);
    editing.pressWithCtrl(at(250, 30), HIT);

    editing.nudgeSelected(10, 0);

    assertTrue(lastSource().contains("at(10, 0)"), lastSource());
    assertFalse(lastSource().contains("at(20, 0)"), lastSource());
  }
}
