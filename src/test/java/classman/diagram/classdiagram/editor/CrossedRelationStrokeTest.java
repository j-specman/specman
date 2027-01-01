package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.render.ClassDiagramScene;
import classman.diagram.classdiagram.render.SceneRelationLine;
import classman.diagram.common.render.DiagramStyle;
import classman.diagram.common.render.ScenePolyline;
import org.junit.jupiter.api.Test;

import java.awt.geom.Point2D;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

class CrossedRelationStrokeTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  /** The horizontal relation is crossed by the vertical one, which is drawn later, so it is cut into two pieces. */
  private static final String CROSSED = "classdiagram {\n  class A (11111111) at(10, 100)\n"
    + "  class B (22222222) at(500, 100)\n  class P (33333333) at(250, 0)\n  class Q (44444444) at(250, 300)\n"
    + "  association (55555555) 11111111 -> 22222222\n    route 11111111.right@20 22222222.left@20\n"
    + "  association (66666666) 33333333 -> 44444444\n    route 33333333.bottom@40 44444444.top@40\n"
    + "  note (77777777) at(10, 400) \"remember\"\n  anchor (88888888) 77777777 -- 33333333\n}";
  private static final double TOLERANCE = 4;

  private final RecordingEditorHost host = new RecordingEditorHost();
  private DiagramEditing editing;
  private PointerControl control;

  private void open() throws Exception {
    editing = new DiagramEditing(CROSSED, host);
    control = new PointerControl(editing, () -> { }, text -> { }, freeBox -> { }, link -> { }, at -> { }, pixels -> pixels);
  }

  private SceneRelationLine crossedLine() {
    return editing.scene().relationLines.get(0);
  }

  /** A quarter along the line, away from the gap where the other line crosses. */
  private Point2D onCrossedLine() {
    List<Point2D> points = crossedLine().points();
    return new Point2D.Double(points.get(0).getX() + (points.get(1).getX() - points.get(0).getX()) / 4,
      points.get(0).getY() + (points.get(1).getY() - points.get(0).getY()) / 4);
  }

  private void assertAllPiecesWidth(double width) {
    ClassDiagramScene shown = editing.scene();
    SceneRelationLine line = shown.relationLines.get(0);
    assertEquals(2, line.drawnLines().size());
    for (ScenePolyline piece : line.drawnLines()) {
      assertEquals(width, piece.strokeWidth);
      assertTrue(shown.elements.stream().anyMatch(element -> element == piece));
    }
  }

  /** All pieces of a selected relation which another line cuts are drawn thicker, not only its marks. */
  @Test
  void selectedCrossedRelationThickInAllPieces() throws Exception {
    open();

    editing.selectAt(onCrossedLine(), TOLERANCE);

    assertAllPiecesWidth(DiagramStyle.SELECTED_LINE_WIDTH);
  }

  /** The same while the end of an anchor line is dragged over the relation which is cut. */
  @Test
  void hoveredCrossedRelationThickInAllPieces() throws Exception {
    open();
    List<Point2D> points = editing.scene().attachLines.get(0).points();
    Point2D middle = new Point2D.Double((points.get(0).getX() + points.get(1).getX()) / 2,
      (points.get(0).getY() + points.get(1).getY()) / 2);
    control.pressed(middle);
    control.released(middle);
    List<Point2D> handles = editing.selectedHandles();

    control.pressed(handles.get(handles.size() - 1));
    control.dragged(onCrossedLine());

    assertAllPiecesWidth(DiagramStyle.SELECTED_LINE_WIDTH);
  }
}
