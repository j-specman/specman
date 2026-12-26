package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** Scaling from the center while a size handle is dragged, without a window. */
class SketchScaleFromCenterTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String BOX = """
      sketchdiagram {
          box (b0b0b0b1) at(100, 100) size(100, 60)
      }""";
  private static final String TRIANGLE = """
      sketchdiagram {
          line (a0a0a0a1) from (150, 100) via (250, 200) (50, 200) to (150, 100)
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

  private SketchDiagramEditing boxSelected() throws Exception {
    SketchDiagramEditing editing = open(BOX);
    editing.press(at(150, 130), HIT, HANDLE);
    editing.endDrag();
    return editing;
  }

  /** A corner handle moves the opposite corner the other way, so the center stays. */
  @Test
  void cornerHandleScalesAroundCenter() throws Exception {
    SketchDiagramEditing editing = boxSelected();
    editing.scaleFromCenter(true);

    editing.press(at(200, 160), HIT, HANDLE);
    editing.dragTo(at(220, 170));
    editing.endDrag();

    assertTrue(lastSource().contains("at(80, 90) size(140, 80)"), lastSource());
    assertEquals(1, host.reportedCount());
  }

  /** A side handle changes one direction only, symmetrically. */
  @Test
  void sideHandleScalesOneDirectionAroundCenter() throws Exception {
    SketchDiagramEditing editing = boxSelected();
    editing.scaleFromCenter(true);

    editing.press(at(100, 130), HIT, HANDLE);
    editing.dragTo(at(80, 130));
    editing.endDrag();

    assertTrue(lastSource().contains("at(80, 100) size(140, 60)"), lastSource());
  }

  /** The key can be pressed or let go in the middle of the drag. */
  @Test
  void keyMayChangeDuringDrag() throws Exception {
    SketchDiagramEditing editing = boxSelected();

    editing.press(at(200, 160), HIT, HANDLE);
    editing.dragTo(at(220, 170));
    editing.scaleFromCenter(true);
    editing.dragTo(at(220, 170));
    editing.endDrag();
    assertTrue(lastSource().contains("at(80, 90) size(140, 80)"), lastSource());

    editing.press(at(220, 170), HIT, HANDLE);
    editing.scaleFromCenter(false);
    editing.dragTo(at(240, 180));
    editing.endDrag();
    assertTrue(lastSource().contains("at(80, 90) size(160, 90)"), lastSource());
  }

  /** With Shift as well the proportions are kept around the center. */
  @Test
  void withShiftProportionsAreKept() throws Exception {
    SketchDiagramEditing editing = boxSelected();
    editing.scaleFromCenter(true);

    editing.press(at(200, 160), HIT, HANDLE);
    editing.dragTo(at(250, 140), true);
    editing.endDrag();

    assertTrue(lastSource().contains("at(50, 70) size(200, 120)"), lastSource());
  }

  /** The least width of a shape with a text holds around the center, too; one without may get much smaller. */
  @Test
  void leastWidthHolds() throws Exception {
    SketchDiagramEditing editing = open(BOX.replace("size(100, 60)", "size(100, 60) \"x\""));
    editing.press(at(150, 130), HIT, HANDLE);
    editing.endDrag();
    editing.scaleFromCenter(true);

    editing.press(at(200, 130), HIT, HANDLE);
    editing.dragTo(at(140, 130));
    editing.endDrag();

    assertTrue(lastSource().contains("at(140, 100) size(20, 60)"), lastSource());
  }

  /** A closed line is scaled around the center of its rectangle, too. */
  @Test
  void closedLineScalesAroundCenter() throws Exception {
    SketchDiagramEditing editing = open(TRIANGLE);
    editing.press(at(150, 150), HIT, HANDLE);
    editing.endDrag();
    editing.scaleFromCenter(true);

    editing.press(at(258, 208), HIT, HANDLE);
    editing.dragTo(at(278, 228));
    editing.endDrag();

    assertTrue(lastSource().contains("from (150, 80) via (270, 220) (30, 220) to (150, 80)"), lastSource());
  }

  /** A press with Ctrl on a handle is no selection press, so the window starts the scaling instead. */
  @Test
  void handleIsFoundAtItsPoint() throws Exception {
    SketchDiagramEditing editing = boxSelected();

    assertTrue(editing.isHandleAt(at(200, 160), HANDLE));
    assertFalse(editing.isHandleAt(at(150, 130), HANDLE));
  }
}
