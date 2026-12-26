package classman.diagram.sketchdiagram.editor;

import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ready-made shapes of the palette, which are closed lines, dropped onto the diagram without a window. */
class SketchPresetShapeTest {
  private static final double HIT = 4;
  private static final double HANDLE = 6;
  private static final String EMPTY = "sketchdiagram (a1b2c3d4) {\n\n}";

  private RecordingSketchEditorHost host;

  private SketchDiagramEditing open(String source) throws Exception {
    host = new RecordingSketchEditorHost(source);
    return new SketchDiagramEditing(source, host, new Random(1));
  }

  private String lastSource() {
    return host.history.get(host.reportedCount());
  }

  /** A triangle is dropped with its top left corner on the grid, as one operation, and is selected. */
  @Test
  void triangleIsDroppedOnTheGrid() throws Exception {
    SketchDiagramEditing editing = open(EMPTY);

    editing.createClosedLine(SketchShapeKind.TRIANGLE, 52, 48);

    assertTrue(lastSource().contains("from (104, 48) via (152, 120) (56, 120) to (104, 48)"), lastSource());
    assertEquals(1, host.reportedCount());
    assertTrue(editing.hasSelection());
  }

  /** Every ready-made shape is a closed line which can be written, read again, and scaled by its size handles. */
  @Test
  void everyPresetIsAClosedLine() throws Exception {
    for (SketchShapeKind kind : SketchShapeKind.values()) {
      if (!kind.isClosedLine()) {
        continue;
      }
      SketchDiagramEditing editing = open(EMPTY);
      editing.createClosedLine(kind, 0, 0);

      SketchDiagramEditing reopened = open(lastSource());
      reopened.press(new Point2D.Double(kind.cornerX(0), kind.cornerY(0) + 0.5), 20, HANDLE);
      reopened.endDrag();

      assertEquals(8, reopened.selectionMarks().squareHandles.size(), kind.name());
    }
  }
}
