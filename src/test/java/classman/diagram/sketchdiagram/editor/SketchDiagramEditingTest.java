package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeHandle;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editing of a sketch diagram without a window: what the mouse and the keys do to the source. */
class SketchDiagramEditingTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";
  private static final String TWO_SHAPES = """
      sketchdiagram {
          settings { grid=10 }
          box (b1b1b1b1) at(40, 30) size(120, 60)
          ellipse (e1e1e1e1) at(240, 30) size(80, 60)
          line (a0a0a0a1) from b1b1b1b1 to e1e1e1e1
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

  private static int handleCount(SketchDiagramEditing editing) {
    return editing.selectionMarks().handles.size() + editing.selectionMarks().squareHandles.size();
  }

  /** The first box in an empty diagram brings the grid, lands on it, has an ID and a size, and is one undo step. */
  @Test
  void firstBoxGivesTheDiagramAGrid() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);

    editing.createBox(47, 33);

    assertTrue(lastSource().contains("grid=8"), lastSource());
    assertTrue(lastSource().matches("(?s).*box \\([0-9a-f]{8}\\) at\\(48, 32\\) size\\(96, 64\\).*"), lastSource());
    assertEquals(1, host.reportedCount());
    assertTrue(editing.hasSelection());
  }

  /** A diagram which has elements but no grid is not given one, and nothing snaps in it. */
  @Test
  void diagramWithoutGridKeepsNone() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box at(0, 0) size(20, 20) }");

    editing.createEllipse(47, 33);

    assertFalse(lastSource().contains("grid"), lastSource());
    assertTrue(lastSource().contains("at(47, 33)"), lastSource());
  }

  /** The topmost element at the point is selected, nothing there takes the selection away. */
  @Test
  void pressSelectsTheElementBelowTheMouse() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(280, 60), HIT, HANDLE);
    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(240, editing.selectionMarks().frames.get(0).getX(), 0.001);

    editing.press(at(500, 500), HIT, HANDLE);
    assertFalse(editing.hasSelection());
  }

  /** A line is hit near its path, not far from it. */
  @Test
  void lineIsHitNearItsPath() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(200, 60), HIT, HANDLE);
    assertTrue(editing.hasSelection());

    editing.press(at(200, 80), HIT, HANDLE);
    assertFalse(editing.hasSelection());
  }

  /** An element in a group selects the group, which is as large as all its members. */
  @Test
  void memberSelectsItsGroup() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            group (9f9f9f9f) {
                box at(0, 0) size(50, 50)
                box at(100, 0) size(50, 50)
            }
        }""");

    editing.press(at(10, 10), HIT, HANDLE);

    assertEquals(150, editing.selectionMarks().frames.get(0).getWidth(), 0.001);
  }

  /** Dragging moves the selection so that its corner lands on the grid, and the end of the drag is one undo step. */
  @Test
  void dragMovesOnTheGrid() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.dragTo(at(77, 63));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(70, 50)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** With the key for it held, dragging moves by the distance of the mouse, off the grid. */
  @Test
  void dragWithoutGrid() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.suspendGrid(true);
    editing.dragTo(at(77, 63));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(67, 53)"), lastSource());
  }

  /** The grid is back when the key is let go in the middle of the drag. */
  @Test
  void gridBackAfterKeyLetGo() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.suspendGrid(true);
    editing.dragTo(at(77, 63));
    editing.suspendGrid(false);
    editing.dragTo(at(77, 63));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(70, 50)"), lastSource());
  }

  /** A new width of the grid is an undo step of its own, and the next drag lands on the new grid; the elements stay. */
  @Test
  void gridWidthChange() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.setGrid(25);
    editing.setGrid(25);

    assertTrue(lastSource().contains("grid=25"), lastSource());
    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30)"), lastSource());
    assertEquals(1, host.reportedCount());

    editing.press(at(50, 40), HIT, HANDLE);
    editing.dragTo(at(77, 63));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(75, 50)"), lastSource());
  }

  /** No grid takes the line out of the source. */
  @Test
  void noGrid() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.setGrid(null);

    assertFalse(lastSource().contains("grid"), lastSource());
    assertEquals(null, editing.grid());
  }

  /** A glued line follows the shape which is moved. */
  @Test
  void gluedLineFollowsItsShape() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    double before = editing.scene().width;

    editing.press(at(280, 60), HIT, HANDLE);
    editing.dragTo(at(480, 60));
    editing.endDrag();

    assertTrue(editing.scene().width > before);
    assertTrue(lastSource().contains("ellipse (e1e1e1e1) at(440, 30)"), lastSource());
  }

  /** A press which doesn't move anything reports nothing. */
  @Test
  void clickWithoutMovingReportsNothing() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.dragTo(at(51, 41));
    editing.endDrag();

    assertEquals(0, host.reportedCount());
  }

  /** Esc during a drag puts everything back. */
  @Test
  void cancelPutsTheElementBack() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.dragTo(at(150, 140));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(40, editing.selectionMarks().frames.get(0).getX(), 0.001);
    assertFalse(editing.cancelDrag());
  }

  /** Deleting a shape takes the lines glued to it along. */
  @Test
  void deletingAShapeDeletesItsLines() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();
    editing.deleteSelected();

    assertFalse(lastSource().contains("box"), lastSource());
    assertFalse(lastSource().contains("line"), lastSource());
    assertTrue(lastSource().contains("ellipse"), lastSource());
    assertFalse(editing.hasSelection());
  }

  /** A group without members is gone, and a closed line takes the lines glued to it along. */
  @Test
  void deletingLeavesNoEmptyGroupAndNoDanglingGlue() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box (b1b1b1b1) at(0, 100) size(50, 50)
            group (9f9f9f9f) {
                line (c1c1c1c1) from (0, 0) via (50, 0) (25, 40) to (0, 0)
            }
            line from b1b1b1b1 to c1c1c1c1
        }""");

    editing.press(at(25, 10), HIT, HANDLE);
    editing.deleteSelected();

    assertFalse(lastSource().contains("group"), lastSource());
    assertFalse(lastSource().contains("c1c1c1c1"), lastSource());
    assertTrue(lastSource().contains("box"), lastSource());
  }

  /** Ctrl+A selects everything of the top level. */
  @Test
  void selectAllTakesEveryElement() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.selectAllElements();

    assertEquals(2, editing.selectionMarks().frames.size());
    assertEquals(2, editing.selectionMarks().handles.size());
  }

  /** A selected line has no frame, only handles at its start, its waypoints and its end. */
  @Test
  void selectedLineShowsHandlesOnly() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { line from (0, 0) via (50, 0) to (50, 40) }");

    editing.press(at(25, 0), HIT, HANDLE);

    assertEquals(0, editing.selectionMarks().frames.size());
    assertEquals(3, editing.selectionMarks().handles.size());
  }

  /** An arrow key moves by the step whatever the grid is, as an operation of its own. */
  @Test
  void nudgeMovesByOnePixel() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();
    assertTrue(editing.canNudge(1, 0));
    editing.nudgeSelected(1, 0);

    assertTrue(lastSource().contains("box (b1b1b1b1) at(41, 30)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** With a grid an arrow key moves by one grid width and Shift by one unit; without one by one unit and ten with Shift. */
  @Test
  void nudgeStepsFollowGrid() throws Exception {
    SketchDiagramEditing withGrid = open(TWO_SHAPES);
    SketchDiagramEditing withoutGrid = open("sketchdiagram { box at(0, 0) size(20, 20) }");

    assertEquals(10, withGrid.plainNudgeStep());
    assertEquals(1, withGrid.shiftNudgeStep());
    assertEquals(1, withoutGrid.plainNudgeStep());
    assertEquals(10, withoutGrid.shiftNudgeStep());
  }

  /** The zoom which the editor had is written to the diagram as one operation, and not again while it is the same. */
  @Test
  void zoomIsRememberedInTheDiagram() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.rememberZoom(150);
    editing.rememberZoom(150);

    assertEquals(1, host.reportedCount());
    assertTrue(lastSource().contains("{\n    settings {\n        grid=10\n        zoom=150\n    }\n"), lastSource());
    assertEquals(Integer.valueOf(150), editing.zoomPercent());
  }

  /** Ctrl+press on an element adds it to the selection, on a selected one takes it out. */
  @Test
  void ctrlPressTogglesAnElement() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();
    editing.pressWithCtrl(at(280, 60), HIT);
    assertEquals(2, editing.selectionMarks().frames.size());

    editing.pressWithCtrl(at(50, 40), HIT);
    assertEquals(1, editing.selectionMarks().frames.size());
  }

  /** The rubber band selects what lies completely inside it, and nothing it only touches. */
  @Test
  void rubberBandSelectsWhatLiesInside() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);

    editing.press(at(0, 0), HIT, HANDLE);
    editing.dragTo(at(170, 100));
    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(at(0, 0).getX(), editing.selectionMarks().rubberBand.getX(), 0.001);

    editing.dragTo(at(50, 50));
    assertEquals(0, editing.selectionMarks().frames.size());
    editing.endDrag();
    assertEquals(0, host.reportedCount());
  }

  /** A rubber band with Ctrl adds to the selection, without it replaces the selection. */
  @Test
  void ctrlRubberBandAddsToTheSelection() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(280, 60), HIT, HANDLE);
    editing.endDrag();

    editing.pressWithCtrl(at(0, 0), HIT);
    editing.dragTo(at(170, 100));
    editing.endDrag();
    assertEquals(2, editing.selectionMarks().frames.size());

    editing.press(at(0, 0), HIT, HANDLE);
    editing.dragTo(at(170, 100));
    editing.endDrag();
    assertEquals(1, editing.selectionMarks().frames.size());
  }

  /** Esc during a rubber band gives the former selection back. */
  @Test
  void cancelledRubberBandGivesTheSelectionBack() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(280, 60), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(0, 0), HIT, HANDLE);
    editing.dragTo(at(170, 100));
    assertTrue(editing.cancelDrag());

    assertEquals(1, editing.selectionMarks().frames.size());
    assertEquals(240, editing.selectionMarks().frames.get(0).getX(), 0.001);
  }

  /** A horizontal line, which has no height, is taken by the rubber band too. */
  @Test
  void rubberBandTakesAHorizontalLine() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { line from (10, 10) to (50, 10) }");

    editing.press(at(0, 0), HIT, HANDLE);
    editing.dragTo(at(60, 20));

    assertTrue(editing.hasSelection());
  }

  /** A selected shape shows eight handles, a box a ninth, and a group none. */
  @Test
  void handlesOfTheSelectedShape() throws Exception {
    SketchDiagramEditing editing = open("""
        sketchdiagram {
            box at(0, 0) size(100, 50)
            ellipse at(200, 0) size(100, 50)
            group { box at(0, 100) size(10, 10) }
        }""");

    editing.press(at(50, 25), HIT, HANDLE);
    assertEquals(9, handleCount(editing));
    assertEquals(8, editing.selectionMarks().squareHandles.size());
    assertEquals(1, editing.selectionMarks().handles.size());
    editing.press(at(250, 25), HIT, HANDLE);
    assertEquals(8, handleCount(editing));
    editing.selectAllElements();
    assertEquals(0, handleCount(editing));
  }

  /** The handle at the bottom right corner changes width and height, snapped to the grid, in one operation. */
  @Test
  void cornerHandleResizesOnTheGrid() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(160, 90), HIT, HANDLE);
    editing.dragTo(at(203, 118));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30) size(160, 90)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** A top left handle moves the left and the top edge, the bottom right corner stays. */
  @Test
  void topLeftHandleKeepsTheOppositeCorner() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(40, 30), HIT, HANDLE);
    editing.dragTo(at(23, 12));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(20, 10) size(140, 80)"), lastSource());
  }

  /** An empty shape can be made very small by its handles, as small as it gets, which a circle as a dot needs. */
  @Test
  void emptyShapeCanBeVerySmall() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(160, 90), HIT, HANDLE);
    editing.dragTo(at(41, 31));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30) size(4, 4)"), lastSource());
  }

  /** A text field can be made narrower than the least width of a box, for a short text in a narrow bar. */
  @Test
  void textFieldCanBeNarrow() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { text (d1d1d1d1) at(40, 30) width=100 \"b1\" }");
    editing.press(at(60, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(140, 40), HIT, HANDLE);
    editing.dragTo(at(58, 40));
    editing.endDrag();

    assertTrue(lastSource().contains("at(40, 30) width=18"), lastSource());
  }

  /** The width of a shape with a text doesn't get below the least width. */
  @Test
  void widthStopsAtTheLeastWidth() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box (b1b1b1b1) at(40, 30) size(120, 60) \"x\" }");
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(160, 60), HIT, HANDLE);
    editing.dragTo(at(45, 60));
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30)") && lastSource().contains("size(20, 60)"),
      lastSource());
  }

  /** The height doesn't get below what the text needs. */
  @Test
  void heightStopsAtTheHeightOfTheText() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box at(0, 0) size(100, 60) \"one two three four five six\" }");
    editing.press(at(50, 30), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(50, 60), HIT, HANDLE);
    editing.dragTo(at(50, 2));
    editing.endDrag();

    int height = Integer.parseInt(lastSource().replaceAll("(?s).*size\\(100, (\\d+)\\).*", "$1"));
    assertTrue(height > 30, lastSource());
  }

  /** A side handle changes the width only, a missing height stays missing. */
  @Test
  void sideHandleLeavesAMissingHeightMissing() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box at(0, 0) width=100 \"x\" }");
    editing.press(at(50, 10), HIT, HANDLE);
    editing.endDrag();
    double middle = editing.selectionMarks().frames.get(0).getCenterY();

    editing.press(at(100, middle), HIT, HANDLE);
    editing.dragTo(at(150, middle));
    editing.endDrag();

    assertTrue(lastSource().contains("width=150"), lastSource());
  }

  /** With Shift a corner handle keeps the proportions: the direction in which the mouse asks more decides. */
  @Test
  void shiftKeepsProportionsAtCornerHandle() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(160, 90), HIT, HANDLE);
    editing.dragTo(at(240, 100), true);
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30) size(200, 100)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** At a top left handle with Shift the bottom right corner stays, and a mouse which asks more height decides. */
  @Test
  void shiftKeepsProportionsAtTopLeftHandle() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(40, 30), HIT, HANDLE);
    editing.dragTo(at(0, 0), true);
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(-20, 0) size(180, 90)"), lastSource());
  }

  /** Shift changes nothing at a side handle. */
  @Test
  void shiftDoesNotAffectSideHandle() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(160, 60), HIT, HANDLE);
    editing.dragTo(at(240, 100), true);
    editing.endDrag();

    assertTrue(lastSource().contains("box (b1b1b1b1) at(40, 30) size(200, 60)"), lastSource());
  }

  /** Shrinking with Shift stops at the size the text needs, with the proportions kept. */
  @Test
  void proportionalShrinkStopsAtTheText() throws Exception {
    SketchDiagramEditing editing = open("sketchdiagram { box at(0, 0) size(100, 60) \"one two three four five six\" }");
    editing.press(at(50, 30), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(100, 60), HIT, HANDLE);
    editing.dragTo(at(5, 5), true);
    editing.endDrag();

    int width = Integer.parseInt(lastSource().replaceAll("(?s).*size\\((\\d+), \\d+\\).*", "$1"));
    int height = Integer.parseInt(lastSource().replaceAll("(?s).*size\\(\\d+, (\\d+)\\).*", "$1"));
    assertTrue(height > 20, lastSource());
    assertEquals(100.0 / 60, (double) width / height, 0.05, lastSource());
  }

  /** Esc during a resize puts the size back. */
  @Test
  void cancelPutsTheSizeBack() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(160, 90), HIT, HANDLE);
    editing.dragTo(at(300, 200));
    assertTrue(editing.cancelDrag());
    editing.endDrag();

    assertEquals(0, host.reportedCount());
    assertEquals(120, editing.selectionMarks().frames.get(0).getWidth(), 0.001);
  }

  /** The radius handle stands on the top edge where the rounding begins and sets the radius from how far right of the
   * corner the mouse is, between 0 and half of the shorter side. */
  @Test
  void radiusHandleSetsTheRadius() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    editing.press(at(42, 30), HIT, HANDLE);
    editing.dragTo(at(60, 30));
    editing.endDrag();
    assertTrue(lastSource().contains("radius=20"), lastSource());

    editing.press(at(60, 30), HIT, HANDLE);
    editing.dragTo(at(500, 30));
    editing.endDrag();
    assertTrue(lastSource().contains("radius=30"), lastSource());

    editing.press(at(70, 30), HIT, HANDLE);
    editing.dragTo(at(0, 30));
    editing.endDrag();
    assertFalse(lastSource().contains("radius"), lastSource());
  }

  /** At radius 0 the radius handle stands on the handle of the top left corner: a press right of the corner takes the
   * radius handle, a press left of it the corner. */
  @Test
  void radiusHandleAndCornerShareTheSpot() throws Exception {
    SketchDiagramEditing editing = open(TWO_SHAPES);
    editing.press(at(50, 40), HIT, HANDLE);
    editing.endDrag();

    assertEquals(ShapeHandle.RADIUS, editing.handleAt(at(42, 30), HANDLE));
    assertEquals(ShapeHandle.NORTH_WEST, editing.handleAt(at(38, 31), HANDLE));
  }

  /** Undo takes back the operation and redo does it again. */
  @Test
  void undoAndRedo() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);
    editing.createBox(50, 30);
    String withBox = editing.source();

    editing.undo();
    assertEquals(EMPTY, editing.source());
    assertFalse(editing.hasSelection());

    editing.redo();
    assertEquals(withBox, editing.source());
  }
}
