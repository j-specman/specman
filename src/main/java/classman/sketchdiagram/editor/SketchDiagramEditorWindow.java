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
import java.awt.event.KeyEvent;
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

    /** @throws SketchDiagramParseException if the source has a syntax error
     * @throws IllegalArgumentException if the diagram has an ID twice, or a line glued to something which isn't there */
    public SketchDiagramEditorWindow(Component owner, String source, SketchEditorHost host)
            throws SketchDiagramParseException {
        super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
        setIconImages(EditorIcons.logoImages());
        EditorTexts texts = new EditorTexts(host.locale());
        editing = new SketchDiagramEditing(source, host);
        setTitle(editing.diagramName() == null
            ? texts.get("window.title.sketch")
            : texts.get("window.title.sketch") + " - " + editing.diagramName());
        canvas = new DiagramCanvas(editing.scene());
        textEditor = new SketchTextEditor(canvas, editing, this::showDiagram);
        canvas.setPointerListener(new SketchPointerControl(editing, this::showDiagram, textEditor::start,
            canvas::toDiagramLength));
        scrollPane = new JScrollPane(canvas);
        copyAndExport = new CopyAndExport(this, texts, canvas, "window.title.sketch", ClassDiagramTransferable::of);
        SketchEditorPalette palette = new SketchEditorPalette(texts,
            screenPoint -> shapeDropped(screenPoint, editing::createBox),
            screenPoint -> shapeDropped(screenPoint, editing::createEllipse),
            screenPoint -> shapeDropped(screenPoint, textEditor::startNewTextField),
            () -> { }, () -> { }, canvas::zoomIn, canvas::zoomOut,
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
        keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllElements);
        keys.bindNudging(canvas, editing::canNudge, editing::nudgeSelected);
        showDiagram();
        WindowPlacement.placeNear(this, owner, scrollPane);
    }

    /** Return edits the text of the selected shape, if one shape is selected. */
    private void editTextOfSelectedShape() {
        AbstractShapeModel_V001 shape = editing.selectedShape();
        if (shape != null) {
            textEditor.start(shape);
        }
    }

    /** Esc puts back what is being dragged first, then takes the selection away, and leaves the editor if there is none. */
    private void escape() {
        if (editing.cancelDrag()) {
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
        canvas.setScene(editing.scene());
        canvas.setSelection(editing.selectionMarks());
        canvas.refreshCursor();
    }

    /** Puts a new shape where its button was dropped, if that is on the diagram. */
    private void shapeDropped(Point screenPoint, BiConsumer<Integer, Integer> create) {
        Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
        if (inDiagram != null) {
            create.accept(inDiagram.x, inDiagram.y);
            showDiagram();
        }
    }
}
