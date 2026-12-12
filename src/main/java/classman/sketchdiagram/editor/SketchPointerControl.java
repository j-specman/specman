package classman.sketchdiagram.editor;

import classman.common.editor.PointerListener;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.util.function.DoubleUnaryOperator;

/** What the mouse does in the sketch diagram editor: a press selects the element below it, dragging moves the
 * selection. Distances which the user judges on the screen are given in pixels and turned into units of the diagram, so
 * they feel the same at every zoom. */
class SketchPointerControl implements PointerListener {
    static final double HIT_PIXELS = 4;

    private final SketchDiagramEditing editing;
    private final Runnable showDiagram;
    private final DoubleUnaryOperator toDiagramLength;

    /** @param showDiagram shows the diagram and the selection as the editing has them now
     * @param toDiagramLength turns a length in pixels of the screen into a length in units of the diagram */
    SketchPointerControl(SketchDiagramEditing editing, Runnable showDiagram, DoubleUnaryOperator toDiagramLength) {
        this.editing = editing;
        this.showDiagram = showDiagram;
        this.toDiagramLength = toDiagramLength;
    }

    @Override
    public Cursor cursorAt(Point2D at) {
        return Cursor.getDefaultCursor();
    }

    @Override
    public void pressed(Point2D at) {
        editing.press(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
        showDiagram.run();
    }

    /** Selecting several elements one by one comes with the rubber band. */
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

    /** Nothing happens yet: a double click will edit the text. */
    @Override
    public void doubleClicked(Point2D at) {
    }

    /** Nothing happens yet: the context menu comes with the text. */
    @Override
    public void contextMenuRequested(Point2D at) {
    }
}
