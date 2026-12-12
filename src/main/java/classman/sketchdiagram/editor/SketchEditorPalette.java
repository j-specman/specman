package classman.sketchdiagram.editor;

import classman.common.editor.AbstractEditorPalette;
import classman.common.editor.ChangeTrackingControls;
import classman.common.editor.EditorTexts;

import java.awt.Point;
import java.util.function.Consumer;

/** The tool bar of the sketch diagram editor. A box, an ellipse or a text field is dragged from its button onto the
 * diagram. Below a separator come the buttons which work on what is there already, see {@link AbstractEditorPalette}. */
class SketchEditorPalette extends AbstractEditorPalette {

    /** @param boxDropped gets the point on the screen where the button of the box was released
     * @param ellipseDropped gets the point on the screen where the button of the ellipse was released
     * @param textFieldDropped gets the point on the screen where the button of the text field was released
     * @param dragSourcePressed is run when the mouse is pressed on the button of a box, an ellipse or a text field, which are dragged
     * and not switched on, so that a tool which is armed is put away
     * @param formatPainterToggled is run when the button for the format painter is pressed
     * @param zoomedIn is run when the button for zooming in is pressed
     * @param zoomedOut is run when the button for zooming out is pressed
     * @param copied is run when the button for copying the diagram to the clipboard is pressed
     * @param exported is run when the button for exporting the diagram to a file is pressed
     * @param changeTracking the buttons of the tracking of changes, which show a text like the others if the palette does */
    SketchEditorPalette(EditorTexts texts, Consumer<Point> boxDropped, Consumer<Point> ellipseDropped,
                        Consumer<Point> textFieldDropped,
                        Runnable dragSourcePressed, Runnable formatPainterToggled, Runnable zoomedIn,
                        Runnable zoomedOut, Runnable copied, Runnable exported, ChangeTrackingControls changeTracking) {
        super(texts, dragSourcePressed, changeTracking);
        addDragButton("box", SketchEditorIcons.BOX, boxDropped);
        addDragButton("ellipse", SketchEditorIcons.ELLIPSE, ellipseDropped);
        addDragButton("textfield", SketchEditorIcons.TEXT_FIELD, textFieldDropped);
        addStandardButtons(formatPainterToggled, zoomedIn, zoomedOut, copied, exported);
    }

    /** Shows whether the format painter is armed, and whether a shape is selected whose look it can pick up. */
    void showFormatPainterState(boolean isArmed, boolean canPickUpFormat) {
        super.showFormatPainter(isArmed, canPickUpFormat);
    }
}
