package classman.sketchdiagram.editor;

import classman.common.editor.AbstractEditorPalette;
import classman.common.editor.ChangeTrackingControls;
import classman.common.editor.EditorTexts;
import classman.common.editor.PaletteVariant;
import classman.common.editor.VariantButton;

import java.awt.Point;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** The tool bar of the sketch diagram editor. A box or an ellipse (the variants of one button) or a text field is dragged from its button onto the
 * diagram. The button for lines, which can draw a line or an arrow, switches a tool on, which draws on the diagram. Below
 * a separator come the
 * buttons which work on what is there already, see {@link AbstractEditorPalette}. */
class SketchEditorPalette extends AbstractEditorPalette {
    private final VariantButton<SketchTool> lineButton;

    /** @param shapeDropped gets the shape of the current variant of the button for shapes and the point on the screen
     * where the button was released
     * @param textFieldDropped gets the point on the screen where the button of the text field was released
     * @param toolToggled is run with the tool of the current variant when the button for lines is pressed
     * @param toolChosen is run with the tool which the user chose in the menu of the button for lines
     * @param dragSourcePressed is run when the mouse is pressed on the button of a box, an ellipse or a text field, which
     * are dragged and not switched on, so that a tool which is armed is put away
     * @param formatPainterToggled is run when the button for the format painter is pressed
     * @param zoomedIn is run when the button for zooming in is pressed
     * @param zoomedOut is run when the button for zooming out is pressed
     * @param copied is run when the button for copying the diagram to the clipboard is pressed
     * @param exported is run when the button for exporting the diagram to a file is pressed
     * @param changeTracking the buttons of the tracking of changes, which show a text like the others if the palette does */
    SketchEditorPalette(EditorTexts texts, BiConsumer<SketchShapeKind, Point> shapeDropped,
                        Consumer<Point> textFieldDropped, Consumer<SketchTool> toolToggled,
                        Consumer<SketchTool> toolChosen, Runnable dragSourcePressed, Runnable formatPainterToggled, Runnable zoomedIn,
                        Runnable zoomedOut, Runnable copied, Runnable exported, ChangeTrackingControls changeTracking) {
        super(texts, dragSourcePressed, changeTracking);
        addVariantDragButton("variantSketchShape", List.of(
            new PaletteVariant<>("box", SketchShapeKind.BOX, SketchEditorIcons.BOX),
            new PaletteVariant<>("ellipse", SketchShapeKind.ELLIPSE, SketchEditorIcons.ELLIPSE)), shapeDropped);
        addDragButton("textfield", SketchEditorIcons.TEXT_FIELD, textFieldDropped);
        lineButton = addVariantToolButton("variantSketchLine", List.of(
            new PaletteVariant<>("line", SketchTool.LINE, SketchEditorIcons.LINE),
            new PaletteVariant<>("arrow", SketchTool.ARROW, SketchEditorIcons.ARROW)), toolToggled, toolChosen);
        addStandardButtons(formatPainterToggled, zoomedIn, zoomedOut, copied, exported);
    }

    /** Shows whether the format painter is armed, and whether a shape is selected whose look it can pick up. */
    void showFormatPainterState(boolean isArmed, boolean canPickUpFormat) {
        super.showFormatPainter(isArmed, canPickUpFormat);
    }

    /** Shows which tool is switched on: the button for lines shows the variant which is armed.
     * @param armed null if none is */
    void showToolArmed(SketchTool armed) {
        if (armed != null) {
            lineButton.showValue(armed);
        }
        lineButton.setSelected(armed != null);
    }
}
