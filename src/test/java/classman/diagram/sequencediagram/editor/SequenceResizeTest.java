package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ResizeSide;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;

import java.awt.Cursor;
import java.awt.geom.Point2D;

import static classman.diagram.sequencediagram.editor.SequenceSelectingTest.THREE_LIFELINES;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SequenceResizeTest {
  static {
    // The scene is measured with the real fonts, which touch AWT and read this property once.
    System.setProperty("java.awt.headless", "true");
  }

  private static final double TOLERANCE = 4;
  /** The head of B is 200 to 280 wide, its middle is 240. */
  private static final Point2D B_RIGHT_EDGE = new Point2D.Double(280, 5);
  private static final Point2D B_LEFT_EDGE = new Point2D.Double(200, 5);

  private final RecordingSequenceEditorHost host = new RecordingSequenceEditorHost(THREE_LIFELINES);

  private static LifelineModel_V001 lifelineOf(SequenceDiagramEditing editing, int index)
      throws SequenceDiagramParseException {
    SequenceDiagramModel_V001 diagram = new SequenceDiagramParser_V001().parse(editing.source());
    return diagram.lifelines().get(index);
  }

  private static void drag(SequenceDiagramEditing editing, Point2D from, double toX) {
    editing.startDrag(from, TOLERANCE);
    editing.dragTo(new Point2D.Double(toX, from.getY()));
    editing.endDrag();
  }

  /** The left and the right side of a head are where its width is changed, along the height of the head and a little
   * beyond the border. Nothing else is: not the middle of the head, not the line below it. */
  @Test
  void sidesOfHead() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);

    assertEquals(ResizeSide.RIGHT, editing.resizeEdgeAt(B_RIGHT_EDGE, TOLERANCE).side);
    assertEquals(ResizeSide.RIGHT, editing.resizeEdgeAt(new Point2D.Double(283, 1), TOLERANCE).side);
    assertEquals(ResizeSide.LEFT, editing.resizeEdgeAt(new Point2D.Double(197, 5), TOLERANCE).side);
    assertEquals("B", editing.resizeEdgeAt(B_LEFT_EDGE, TOLERANCE).item.lifeline.name);
    assertNull(editing.resizeEdgeAt(new Point2D.Double(240, 5), TOLERANCE));
    assertNull(editing.resizeEdgeAt(new Point2D.Double(286, 5), TOLERANCE));
    assertNull(editing.resizeEdgeAt(new Point2D.Double(280, 200), TOLERANCE));
  }

  /** Dragging the right side gives the head the width: the left side stays, so the middle moves by half of the change.
   * The other lifelines keep their places. */
  @Test
  void rightSideDragged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);

    drag(editing, B_RIGHT_EDGE, 320);

    LifelineModel_V001 b = lifelineOf(editing, 1);
    assertEquals(120, b.width);
    assertEquals(260, b.x);
    assertEquals(100, lifelineOf(editing, 0).x);
    assertEquals(380, lifelineOf(editing, 2).x);
    assertNull(lifelineOf(editing, 0).width);
    assertEquals(1, host.reportedCount());
  }

  /** Dragging the left side: the right side stays. The press at the edge selects the lifeline. */
  @Test
  void leftSideDragged() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);

    drag(editing, B_LEFT_EDGE, 180);

    LifelineModel_V001 b = lifelineOf(editing, 1);
    assertEquals(100, b.width);
    assertEquals(230, b.x);
    assertEquals("B", editing.selectedLifeline().name);
  }

  /** The head is not made narrower than the widest word of its name, which a wrapping can't make smaller: that is the
   * width which a head of that word alone has. */
  @Test
  void notNarrowerThanWidestWord() throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline \"Confidentiality Check\" (11111111) at(200)\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
    editing.selectAt(new Point2D.Double(200, 5));
    double startWidth = editing.selectedArea().getWidth();
    double wordWidth = headWidthOf("Confidentiality");

    drag(editing, new Point2D.Double(200 + startWidth / 2, 5), 0);

    assertTrue(wordWidth < startWidth);
    assertEquals(wordWidth, editing.selectedArea().getWidth(), 1.0);
  }

  private static double headWidthOf(String name) throws SequenceDiagramParseException {
    String source = "sequencediagram {\n  lifeline " + name + " (11111111) at(200)\n}";
    SequenceDiagramEditing editing = new SequenceDiagramEditing(source, new RecordingSequenceEditorHost(source));
    editing.selectAt(new Point2D.Double(200, 5));
    return editing.selectedArea().getWidth();
  }

  /** A head which is let go with a width that puts it too close to another one gets its old width back, and the
   * history gets no entry. */
  @Test
  void tooCloseIsRejected() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);

    drag(editing, B_RIGHT_EDGE, 335);

    assertEquals(THREE_LIFELINES, editing.source());
    assertEquals(0, host.reportedCount());
    assertFalse(editing.canUndo());
  }

  /** A cancelled drag gives back the width and the places. */
  @Test
  void cancelledResize() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    editing.startDrag(B_RIGHT_EDGE, TOLERANCE);
    editing.dragTo(new Point2D.Double(320, 5));

    assertTrue(editing.cancelDrag());

    assertEquals(THREE_LIFELINES, editing.source());
    assertEquals(0, host.reportedCount());
    assertEquals(80, editing.selectedArea().getWidth(), 0.001);
  }

  /** Undo takes back the width and the positions in one step. */
  @Test
  void undoTakesBackWidth() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    drag(editing, B_RIGHT_EDGE, 320);

    editing.undo();

    assertEquals(THREE_LIFELINES, editing.source());
  }

  /** The cursor tells the change of the width at the sides of a head, and is the arrow elsewhere. */
  @Test
  void cursorAtSides() throws SequenceDiagramParseException {
    SequenceDiagramEditing editing = new SequenceDiagramEditing(THREE_LIFELINES, host);
    SequencePointerControl pointer = new SequencePointerControl(editing, () -> { }, () -> { }, area -> { }, note -> { }, name -> { }, type -> { }, lifeline -> { }, tag -> { }, target -> { }, freeBox -> { }, link -> { }, point -> { },
      pixels -> pixels);

    assertEquals(Cursor.E_RESIZE_CURSOR, pointer.cursorAt(B_RIGHT_EDGE).getType());
    assertEquals(Cursor.W_RESIZE_CURSOR, pointer.cursorAt(B_LEFT_EDGE).getType());
    assertEquals(Cursor.DEFAULT_CURSOR, pointer.cursorAt(new Point2D.Double(240, 5)).getType());
  }
}
