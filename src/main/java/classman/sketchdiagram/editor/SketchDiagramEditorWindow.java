package classman.sketchdiagram.editor;

import classman.classdiagram.clipboard.ClassDiagramTransferable;
import classman.common.editor.ChangeTrackingControls;
import classman.common.editor.CopyAndExport;
import classman.common.editor.DiagramCanvas;
import classman.common.editor.DropPoint;
import classman.common.editor.EditorIcons;
import classman.common.editor.EditorKeys;
import classman.common.editor.EditorTexts;
import classman.common.editor.WindowPlacement;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.io.SketchDiagramParseException;

import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.function.BiConsumer;

/** The window in which a sketch diagram is edited. It is modal: While it is open the rest of the application can't be
 * operated, so nothing else changes the diagram. Esc and closing the window leave the editor, every operation has
 * already been reported to the host when it was completed. */
public class SketchDiagramEditorWindow extends JDialog {
    private final SketchDiagramEditing editing;
    private final DiagramCanvas canvas;
    private final JScrollPane scrollPane;
    private final CopyAndExport copyAndExport;
    private final SketchTextEditor textEditor;
    private final SketchEditorHost host;
    private final EditorTexts texts;
    private final SketchEditorPalette palette;

    /** @throws SketchDiagramParseException if the source has a syntax error
     * @throws IllegalArgumentException if the diagram has an ID twice, or a line glued to something which isn't there */
    public SketchDiagramEditorWindow(Component owner, String source, SketchEditorHost host)
            throws SketchDiagramParseException {
        super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
        setIconImages(EditorIcons.logoImages());
        this.host = host;
        texts = new EditorTexts(host.locale());
        editing = new SketchDiagramEditing(source, host);
        setTitle(editing.diagramName() == null
            ? texts.get("window.title.sketch")
            : texts.get("window.title.sketch") + " - " + editing.diagramName());
        canvas = new DiagramCanvas(editing.scene());
        textEditor = new SketchTextEditor(canvas, editing, this::showDiagram);
        canvas.setPointerListener(new SketchPointerControl(editing, this::showDiagram, textEditor::start,
            this::showContextMenu, canvas::toDiagramLength));
        scrollPane = new JScrollPane(canvas);
        copyAndExport = new CopyAndExport(this, texts, canvas, "window.title.sketch", ClassDiagramTransferable::of);
        palette = new SketchEditorPalette(texts,
            this::shapeDropped,
            screenPoint -> shapeDropped(screenPoint, textEditor::startNewTextField), this::toggleTool,
            this::armTool,
            this::putToolsAway, this::toggleFormatPainter, canvas::zoomIn, canvas::zoomOut, this::toggleGridVisible, this::chooseGridWidth,
            () -> copyAndExport.copy(editing.plainScene(), editing.source()),
            () -> copyAndExport.export(editing.plainScene(), editing.source()),
            new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(),
                EditorIcons.SIZE));
        getContentPane().add(palette, BorderLayout.WEST);
        getContentPane().add(scrollPane, BorderLayout.CENTER);

        pack();
        setSize(Math.max(WindowPlacement.MIN_EDITOR_WIDTH, getWidth()),
            Math.max(WindowPlacement.MIN_EDITOR_HEIGHT, getHeight()));
        EditorKeys keys = new EditorKeys(getRootPane(), textEditor::isEditing, this::showDiagram);
        keys.bindEscape(this::escape);
        keys.bindUndoRedo(editing);
        keys.bindDelete(editing::deleteSelected);
        keys.bind(KeyEvent.VK_ENTER, 0, this::editTextOfSelectedShape);
        keys.bindMenuShortcut(KeyEvent.VK_B, () -> editing.changeFormat(shapes -> shapes.setBold(!shapes.allBold())));
        keys.bindMenuShortcut(KeyEvent.VK_I, () -> editing.changeFormat(shapes -> shapes.setItalic(!shapes.allItalic())));
        keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllElements);
        keys.bindMenuShortcut(KeyEvent.VK_C, this::copySelectionOrDiagram);
        keys.bindMenuShortcut(KeyEvent.VK_X, this::cutSelection);
        keys.bindMenuShortcut(KeyEvent.VK_V, this::pasteFromClipboard);
        keys.bind(SketchShortcuts.GROUP, editing::groupSelected);
        keys.bind(SketchShortcuts.UNGROUP, editing::ungroupSelected);
        keys.bind(SketchShortcuts.TO_FRONT, editing::selectedToFront);
        keys.bind(SketchShortcuts.TO_BACK, editing::selectedToBack);
        keys.bindNudging(canvas, editing::canNudge, editing::nudgeSelected);
        showDiagram();
        WindowPlacement.placeNear(this, owner, scrollPane);
    }

    /** Ctrl+C: the selected elements as a sketch diagram of their own, the whole diagram if nothing is selected. */
    private void copySelectionOrDiagram() {
        SketchClip clip = editing.clipOfSelection();
        if (clip == null) {
            copyAndExport.copy(editing.plainScene(), editing.source());
        }
        else {
            copyAndExport.copy(clip.scene, clip.source);
        }
    }

    private void cutSelection() {
        SketchClip clip = editing.clipOfSelection();
        if (clip != null) {
            copyAndExport.copy(clip.scene, clip.source);
            editing.deleteSelected();
        }
    }

    private void pasteFromClipboard() {
        String source = SketchClipboardSource.read();
        if (source != null) {
            editing.paste(source);
        }
    }

    /** Return edits the text of the selected shape, if one shape is selected. */
    private void editTextOfSelectedShape() {
        AbstractShapeModel_V001 shape = editing.selectedShape();
        if (shape != null) {
            textEditor.start(shape);
        }
    }

    private void toggleFormatPainter() {
        editing.toggleFormatPainter();
        showDiagram();
    }

    /** A press on the grid button shows or hides the dots; a diagram which has no grid is given one, with its dots shown. */
    private void toggleGridVisible() {
        if (editing.grid() == null) {
            editing.setGrid(SketchDiagramEditing.DEFAULT_GRID);
            canvas.setGridVisible(true);
        }
        else {
            canvas.setGridVisible(!canvas.isGridVisible());
        }
        showDiagram();
    }

    /** A width chosen in the menu of the grid button gives the diagram that grid, and shows its dots. */
    private void chooseGridWidth(Integer width) {
        editing.setGrid(width);
        canvas.setGridVisible(true);
        showDiagram();
    }

    private void armTool(SketchTool tool) {
        editing.armTool(tool);
        showDiagram();
    }

    private void toggleTool(SketchTool tool) {
        editing.toggleTool(tool);
        showDiagram();
    }

    private void putToolsAway() {
        editing.disarmFormatPainter();
        editing.disarmTool();
        showDiagram();
    }

    /** Shows the menu of the selected shapes and lines at the point of the diagram, if the point or the selection has some. */
    private void showContextMenu(Point2D at) {
        if (!editing.selectForMenuAt(at, canvas.toDiagramLength(SketchPointerControl.HIT_PIXELS))) {
            showDiagram();
            return;
        }
        showDiagram();
        Rectangle where = canvas.toCanvas(new Rectangle2D.Double(at.getX(), at.getY(), 0, 0));
        new SketchContextMenu(editing, texts, this::chooseStyle, this::chooseLineStyle, this::showDiagram).show(canvas, where.x, where.y);
    }

    /** Asks the user for the style and the look of the selected lines, starting from those of the first one.
     * @return null if the user cancels */
    private SketchLineChoice chooseLineStyle() {
        LineFormatting formatting = editing.lineFormattingOfSelection();
        return SketchLineDialog.of(this, formatting, formatting.first().style.copy(), host.renderer(), host.changeSets(),
            texts).chooseLook();
    }

    /** Asks the user for the style and the font look of the selected shapes, starting from those of the first one.
     * @return null if the user cancels */
    private SketchStyleChoice chooseStyle() {
        ShapeFormatting formatting = editing.formattingOfSelection();
        return SketchStyleDialog.of(this, formatting, formatting.first().style.copy(), host.renderer(), host.changeSets(),
            texts).chooseLook();
    }

    /** Esc puts back what is being dragged first, then puts a tool or the format painter away, then takes the selection away, and leaves the editor if there is none. */
    private void escape() {
        if (editing.cancelDrag()) {
            showDiagram();
        }
        else if (editing.isToolArmed() || editing.isFormatPainterArmed()) {
            editing.disarmTool();
            editing.disarmFormatPainter();
            showDiagram();
        }
        else if (editing.hasSelection()) {
            editing.deselect();
            showDiagram();
        }
        else {
            dispose();
        }
    }

    private void showDiagram() {
        canvas.setGrid(editing.grid());
        palette.showGridState(editing.grid(), canvas.isGridVisible());
        canvas.setScene(editing.scene());
        canvas.setSelection(editing.selectionMarks());
        palette.showFormatPainterState(editing.isFormatPainterArmed(), editing.canPickUpFormat());
        palette.showToolArmed(editing.armedTool());
        canvas.refreshCursor();
    }

    /** Puts a new shape where its button was dropped, if that is on the diagram. */
    private void shapeDropped(SketchShapeKind kind, Point screenPoint) {
        shapeDropped(screenPoint, (x, y) -> createShape(kind, x, y));
    }

    private void createShape(SketchShapeKind kind, int x, int y) {
        if (kind.isClosedLine()) {
            editing.createClosedLine(kind, x, y);
        }
        else if (kind == SketchShapeKind.BOX) {
            editing.createBox(x, y);
        }
        else {
            editing.createEllipse(x, y);
        }
    }

    private void shapeDropped(Point screenPoint, BiConsumer<Integer, Integer> create) {
        Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
        if (inDiagram != null) {
            create.accept(inDiagram.x, inDiagram.y);
            showDiagram();
        }
    }
}
