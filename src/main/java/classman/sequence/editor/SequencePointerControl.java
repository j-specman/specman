package classman.sequence.editor;

import classman.editor.PointerListener;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.util.function.DoubleUnaryOperator;

/** What the mouse does in the sequence diagram editor: a press selects the lifeline below it, dragging moves it
 * sideways. Distances which the user judges on the screen are given in pixels and turned into units of the diagram, so
 * they feel the same at every zoom. */
class SequencePointerControl implements PointerListener {
  static final double HIT_PIXELS = 4;

  private final SequenceDiagramEditing editing;
  private final Runnable showDiagram;
  private final DoubleUnaryOperator toDiagramLength;

  /** @param showDiagram shows the diagram and the selection as the editing has them now
   * @param toDiagramLength turns a length in pixels of the screen into a length in units of the diagram */
  SequencePointerControl(SequenceDiagramEditing editing, Runnable showDiagram, DoubleUnaryOperator toDiagramLength) {
    this.editing = editing;
    this.showDiagram = showDiagram;
    this.toDiagramLength = toDiagramLength;
  }

  @Override
  public Cursor cursorAt(Point2D at) {
    return Cursor.getDefaultCursor();
  }

  /** A press selects what is below it. Dragging moves the selected lifeline. */
  @Override
  public void pressed(Point2D at) {
    editing.selectAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
    editing.startDrag(at);
    showDiagram.run();
  }

  /** There is only one lifeline selected at a time, so Ctrl makes no difference. */
  @Override
  public void pressedWithCtrl(Point2D at) {
    pressed(at);
  }

  @Override
  public void dragged(Point2D at) {
    editing.dragTo(at);
    showDiagram.run();
  }

  @Override
  public void released(Point2D at) {
    editing.endDrag();
    showDiagram.run();
  }

  /** There is nothing to change in place yet, so a double click only selects. */
  @Override
  public void doubleClicked(Point2D at) {
    editing.selectAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
    showDiagram.run();
  }

  /** There is no context menu yet. */
  @Override
  public void contextMenuRequested(Point2D at) {
    editing.selectAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
    showDiagram.run();
  }
}
