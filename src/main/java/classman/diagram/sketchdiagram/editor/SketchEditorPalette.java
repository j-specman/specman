package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.AbstractEditorPalette;
import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.PaletteVariant;
import classman.diagram.common.editor.VariantButton;
import classman.diagram.common.render.VectorImage;

import javax.swing.JToggleButton;
import java.awt.Point;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

/** The tool bar of the sketch diagram editor. A shape (the variants of one button) is dragged from its button onto the
 * diagram, or its tool is switched on by a click on the button or a choice in its menu and then used on the diagram, as
 * the tool of the button for lines, which can draw a line or an arrow. A text field is dragged from its button, or its tool
 * is switched on by a click on the button, and a click on the diagram starts the text field. Below a
 * separator come the buttons which work on what is there already, see {@link AbstractEditorPalette}. */
class SketchEditorPalette extends AbstractEditorPalette {
    private final VariantButton<SketchTool> shapeButton;
    private final VariantButton<SketchTool> lineButton;
    /** Null if the host has no icon to offer. */
    private final VariantButton<String> iconButton;
    private final JToggleButton textFieldButton;
    private final GridButton gridButton;

    /** @param shapeDropped gets the shape of the current variant of the button for shapes and the point on the screen
     * where the button was released
     * @param textFieldDropped gets the point on the screen where the button of the text field was released
     * @param toolToggled is run with the tool of the current variant when the button for shapes or the button for lines,
     * or with the tool of the text field when its button, is pressed, and its tool is not on
     * @param toolChosen is run with the tool which the user chose in the menu of the button for shapes or lines
     * @param dragSourcePressed is run when the mouse is pressed on the button of a shape or a text field, which can be
     * dragged, so that a tool which is armed is put away
     * @param formatPainterToggled is run when the button for the format painter is pressed
     * @param zoomedIn is run when the button for zooming in is pressed
     * @param zoomedOut is run when the button for zooming out is pressed
     * @param gridToggled is run when the button which shows or hides the dots of the grid is pressed
     * @param gridWidthChosen is run with the width of the grid which the user chose in the menu of that button, null for no grid
     * @param copied is run when the button for copying the diagram to the clipboard is pressed
     * @param exported is run when the button for exporting the diagram to a file is pressed
     * @param icons the icons of the configurations of the host, by their names; the button for icons is missing if there
     * is none
     * @param iconToggled is run with the name of the current configuration when the button for icons is pressed
     * @param iconChosen is run with the name of the configuration which the user chose in the menu of that button
     * @param changeTracking the buttons of the tracking of changes, which show a text like the others if the palette does */
    SketchEditorPalette(EditorTexts texts, BiConsumer<SketchShapeKind, Point> shapeDropped,
                        Consumer<Point> textFieldDropped, Consumer<SketchTool> toolToggled,
                        Consumer<SketchTool> toolChosen, Runnable dragSourcePressed, Runnable formatPainterToggled, Runnable zoomedIn,
                        Runnable zoomedOut, Runnable gridToggled, Consumer<Integer> gridWidthChosen, Runnable copied,
                        Runnable exported, ChangeTrackingControls changeTracking, Map<String, VectorImage> icons,
                        Consumer<String> iconToggled, Consumer<String> iconChosen) {
        super(texts, dragSourcePressed, changeTracking);
        gridButton = new GridButton(texts, gridWidthChosen);
        shapeButton = addVariantDragToolButton("variantSketchShape", List.of(
            new PaletteVariant<>("box", SketchTool.BOX, SketchEditorIcons.BOX),
            new PaletteVariant<>("ellipse", SketchTool.ELLIPSE, SketchEditorIcons.ELLIPSE),
            new PaletteVariant<>("triangle", SketchTool.TRIANGLE, SketchEditorIcons.TRIANGLE)),
            (tool, screenPoint) -> shapeDropped.accept(tool.shape, screenPoint), toolToggled, toolChosen);
        textFieldButton = addDragToolButton("textfield", SketchEditorIcons.TEXT_FIELD, textFieldDropped,
            () -> toolToggled.accept(SketchTool.TEXT_FIELD));
        iconButton = icons.isEmpty() ? null
            : addVariantToolButton("variantSketchIcon", iconVariants(icons), iconToggled, iconChosen);
        lineButton = addVariantToolButton("variantSketchLine", List.of(
            new PaletteVariant<>("line", SketchTool.LINE, SketchEditorIcons.LINE),
            new PaletteVariant<>("arrow", SketchTool.ARROW, SketchEditorIcons.ARROW)), toolToggled, toolChosen);
        addStandardButtons(formatPainterToggled, zoomedIn, zoomedOut,
            () -> addToolButton("grid", SketchEditorIcons.GRID, gridButton, gridToggled), copied, exported);
    }

    private static List<PaletteVariant<String>> iconVariants(Map<String, VectorImage> icons) {
        List<PaletteVariant<String>> variants = new ArrayList<>();
        for (Map.Entry<String, VectorImage> icon : icons.entrySet()) {
            variants.add(new IconVariant(icon.getKey(), icon.getValue()));
        }
        return variants;
    }

    /** Shows the grid of the diagram and whether its dots are shown.
     * @param width null if the diagram has no grid */
    void showGridState(Integer width, boolean areDotsShown) {
        gridButton.showGrid(width, areDotsShown);
    }

    /** Shows whether the format painter is armed, and whether a shape is selected whose look it can pick up. */
    void showFormatPainterState(boolean isArmed, boolean canPickUpFormat) {
        super.showFormatPainter(isArmed, canPickUpFormat);
    }

    /** Shows which tool is switched on: the button which has it shows the variant which is armed.
     * @param armed null if none is
     * @param armedIcon the configuration whose icon the tool for icons puts, null if that tool is not on */
    void showToolArmed(SketchTool armed, String armedIcon) {
        for (VariantButton<SketchTool> button : List.of(shapeButton, lineButton)) {
            boolean isOnThisButton = armed != null && button.offers(armed);
            if (isOnThisButton) {
                button.showValue(armed);
            }
            button.setSelected(isOnThisButton);
        }
        textFieldButton.setSelected(armed == SketchTool.TEXT_FIELD);
        if (iconButton != null) {
            if (armedIcon != null) {
                iconButton.showValue(armedIcon);
            }
            iconButton.setSelected(armedIcon != null);
        }
    }
}
