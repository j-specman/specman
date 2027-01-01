package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertTrue;

/** A diagram which has elements but no grid: every tool puts its shape where the mouse is, without a grid. */
class SketchPlacementWithoutGridTest {
  private static final String WITHOUT_GRID = "sketchdiagram (a1b2c3d4) {\n    box (b0b0b0b1) at(0, 0) size(100, 60)\n}";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open() throws Exception {
    host = new RecordingSketchEditorHost(WITHOUT_GRID);
    return new SketchDiagramEditing(WITHOUT_GRID, host, new Random(1));
  }

  private void clickAt(SketchDiagramEditing editing, double x, double y) {
    editing.press(new Point2D.Double(x, y), 4, 6);
    editing.endDrag();
  }

  /** The box tool works in a diagram without a grid, and the box stands exactly where the click was. */
  @Test
  void boxToolWorks() throws Exception {
    SketchDiagramEditing editing = open();
    editing.toggleTool(SketchTool.BOX);

    clickAt(editing, 253, 147);

    assertTrue(host.history.get(host.reportedCount()).contains("at(253, 147)"), host.history.get(host.reportedCount()));
  }

  /** The ellipse tool works in a diagram without a grid. */
  @Test
  void ellipseToolWorks() throws Exception {
    SketchDiagramEditing editing = open();
    editing.toggleTool(SketchTool.ELLIPSE);

    clickAt(editing, 253, 147);

    assertTrue(host.history.get(host.reportedCount()).contains("ellipse"), host.history.get(host.reportedCount()));
  }

  /** The tool for icons works in a diagram without a grid. */
  @Test
  void iconToolWorks() throws Exception {
    SketchDiagramEditing editing = open();
    editing.armIcon("Service");

    clickAt(editing, 253, 147);

    assertTrue(host.history.get(host.reportedCount()).contains("icon"), host.history.get(host.reportedCount()));
  }

  /** The tool for text fields works in a diagram without a grid. */
  @Test
  void textFieldToolWorks() throws Exception {
    SketchDiagramEditing editing = open();
    editing.toggleTool(SketchTool.TEXT_FIELD);

    clickAt(editing, 253, 147);

    assertTrue(editing.pendingTextField() != null);
  }
}
