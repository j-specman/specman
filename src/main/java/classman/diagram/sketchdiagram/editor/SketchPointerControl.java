package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeHandle;
import classman.diagram.common.editor.PointerListener;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;

import java.awt.Cursor;
import java.awt.geom.Point2D;
import java.util.function.Consumer;
import java.util.function.DoubleUnaryOperator;

/** What the mouse does in the sketch diagram editor: a press selects the element below it or takes hold of a handle of the
 * selected shape, dragging moves the selection or changes the shape, a press on empty ground starts a rubber band.
 * Distances which the user judges on the screen are given in pixels and turned into units of the diagram, so they feel the
 * same at every zoom. */
class SketchPointerControl implements PointerListener {
    static final double HIT_PIXELS = 4;
    static final double HANDLE_PIXELS = 6;

    private final SketchDiagramEditing editing;
    private final Runnable showDiagram;
    private final DoubleUnaryOperator toDiagramLength;
    private final Consumer<AbstractShapeModel_V001> editText;
    private final Consumer<LinkModel_V001> editLinkName;
    private final Consumer<AbstractShapeModel_V001> startTypingIntoTextField;
    private final Consumer<Point2D> showContextMenu;

    /** @param showDiagram shows the diagram and the selection as the editing has them now
     * @param editText starts to edit the text of a shape
     * @param editLinkName starts to edit the name of a link
     * @param startTypingIntoTextField starts the typing into the new text field which was just put on the diagram
     * @param showContextMenu shows the menu of the selected shapes at the point, after the element there is selected
     * @param toDiagramLength turns a length in pixels of the screen into a length in units of the diagram */
    SketchPointerControl(SketchDiagramEditing editing, Runnable showDiagram, Consumer<AbstractShapeModel_V001> editText,
                         Consumer<LinkModel_V001> editLinkName,
                         Consumer<AbstractShapeModel_V001> startTypingIntoTextField, Consumer<Point2D> showContextMenu,
                         DoubleUnaryOperator toDiagramLength) {
        this.editText = editText;
        this.editLinkName = editLinkName;
        this.startTypingIntoTextField = startTypingIntoTextField;
        this.showContextMenu = showContextMenu;
        this.editing = editing;
        this.showDiagram = showDiagram;
        this.toDiagramLength = toDiagramLength;
    }

    /** The cursor is a hand while the format painter is armed, and over a handle of the selected shape it shows what
     * dragging it does. */
    @Override
    public Cursor cursorAt(Point2D at) {
        if (editing.isFormatPainterArmed()) {
            return Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
        }
        if (editing.isToolArmed()) {
            return Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR);
        }
        if (editing.isOnLineHandle(at, toDiagramLength.applyAsDouble(HANDLE_PIXELS))) {
            return Cursor.getPredefinedCursor(Cursor.HAND_CURSOR);
        }
        ShapeHandle handle = editing.handleAt(at, toDiagramLength.applyAsDouble(HANDLE_PIXELS));
        return Cursor.getPredefinedCursor(handle == null ? Cursor.DEFAULT_CURSOR : handle.cursor);
    }

    /** The grid is switched off while the user holds the key for that, see {@link common.input.UiInputConventions}. */
    @Override
    public void gridSuspended(boolean isSuspended) {
        editing.suspendGrid(isSuspended);
    }

    /** Scaling from the center is switched on while the user holds the key for that, see {@link common.input.UiInputConventions}. */
    @Override
    public void scalesFromCenter(boolean isFromCenter) {
        editing.scaleFromCenter(isFromCenter);
    }

    /** A press selects what is below it; while the format painter is armed it gives the shape below it the look which
     * was picked up. */
    @Override
    public void pressed(Point2D at) {
        if (editing.isFormatPainterArmed()) {
            editing.paintFormatAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
            showDiagram.run();
            return;
        }
        editing.press(at, toDiagramLength.applyAsDouble(HIT_PIXELS), toDiagramLength.applyAsDouble(HANDLE_PIXELS));
        showDiagram.run();
    }

    /** Ctrl and a press on a handle of the selection takes hold of the handle, to scale around the center; elsewhere
     * it adds to the selection. */
    @Override
    public void pressedWithCtrl(Point2D at) {
        if (editing.isFormatPainterArmed() || editing.isToolArmed()
            || editing.isHandleAt(at, toDiagramLength.applyAsDouble(HANDLE_PIXELS))) {
            pressed(at);
            return;
        }
        editing.pressWithCtrl(at, toDiagramLength.applyAsDouble(HIT_PIXELS));
        showDiagram.run();
    }

    @Override
    public void dragged(Point2D at) {
        dragged(at, false);
    }

    /** Shift keeps the proportions while a corner handle of a size is dragged. */
    @Override
    public void dragged(Point2D at, boolean isShiftDown) {
        editing.dragTo(at, isShiftDown);
        showDiagram.run();
    }

    /** With the tool of the text field on, the release puts the text field, which got the width the mouse was pulled open
     * to, and starts the typing into it. */
    @Override
    public void released(Point2D at) {
        boolean wasPlacingTextField = editing.armedTool() == SketchTool.TEXT_FIELD;
        editing.endDrag();
        showDiagram.run();
        AbstractShapeModel_V001 field = wasPlacingTextField ? editing.pendingTextField() : null;
        if (field != null) {
            startTypingIntoTextField.accept(field);
        }
    }

    /** A double click on a line puts a waypoint there, or takes the waypoint there out; on a box, an ellipse or a text
     * field it edits the text. One on the icon of a link opens what it leads to, one on its name lets the user change
     * the name. */
    @Override
    public void doubleClicked(Point2D at) {
        if (editing.isToolArmed() || editing.isFormatPainterArmed()) {
            return;
        }
        if (editing.editWaypointAt(at, toDiagramLength.applyAsDouble(HIT_PIXELS),
            toDiagramLength.applyAsDouble(HANDLE_PIXELS))) {
            showDiagram.run();
            return;
        }
        if (editing.linkAt(at) != null) {
            editing.linkEditing().doubleClickedSelectedLink(at, editLinkName);
            return;
        }
        AbstractShapeModel_V001 shape = editing.shapeAt(at);
        if (shape != null) {
            editText.accept(shape);
        }
    }

    /** The menu of the shapes, if the point is on one or the selection has some. */
    @Override
    public void contextMenuRequested(Point2D at) {
        showContextMenu.accept(at);
    }
}
