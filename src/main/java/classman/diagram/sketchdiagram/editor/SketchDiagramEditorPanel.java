package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.editor.shape.ShapeStyleDialog;
import classman.diagram.classdiagram.clipboard.ClassDiagramTransferable;
import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.CopyAndExport;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.DropPoint;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.editor.LinkContextMenu;
import classman.diagram.common.editor.LinkTip;
import classman.diagram.common.editor.EditorViewPort;
import classman.diagram.common.editor.EditorZoom;
import classman.diagram.common.editor.EmbeddedDiagramEditor;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.model.v001.shape.IconModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;

import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Function;

/** The editor of a sketch diagram: palette and canvas with everything which belongs to them. It knows nothing about
 * the window around it, which decides about Esc, the title and the size. Every operation has already been reported to
 * the host when it was completed. */
public class SketchDiagramEditorPanel extends JPanel implements EmbeddedDiagramEditor {
    private final SketchDiagramEditing editing;
    private final DiagramCanvas canvas;
    private final JScrollPane scrollPane;
    private final EditorZoom zoom;
    private final CopyAndExport copyAndExport;
    private final SketchClipboardActions clipboard;
    private final SketchTextEditor textEditor;
    private final SketchEditorHost host;
    private final EditorTexts texts;
    private final ChangeTrackingControls changeTracking;
    private SketchEditorPalette palette;

    /** @param keyCondition when the keys of the diagram work, one of the conditions of
     * {@link javax.swing.JComponent#registerKeyboardAction}: in a window of its own for the whole window, embedded
     * only while the focus is inside the panel
     * @throws SketchDiagramParseException if the source has a syntax error
     * @throws IllegalArgumentException if the diagram has an ID twice, or a line glued to something which is not there */
    public SketchDiagramEditorPanel(String source, SketchEditorHost host, int keyCondition)
            throws SketchDiagramParseException {
        super(new BorderLayout());
        this.host = host;
        texts = new EditorTexts(host.locale());
        editing = new SketchDiagramEditing(source, host);
        canvas = new DiagramCanvas(editing.scene());
        zoom = new EditorZoom(canvas, editing.zoomPercent(), editing::rememberZoom);
        textEditor = new SketchTextEditor(canvas, editing, this::showDiagram);
        canvas.setPointerListener(new SketchPointerControl(editing, this::showDiagram, textEditor::start,
            textEditor::startLinkName, textEditor::startTypingIntoPendingTextField, this::showContextMenu, canvas::toDiagramLength));
        scrollPane = new JScrollPane(canvas);
        canvas.setToolTipSource(tipSource());
        copyAndExport = new CopyAndExport(this, texts, canvas, "window.title.sketch", ClassDiagramTransferable::of);
        clipboard = new SketchClipboardActions(editing, copyAndExport);
        changeTracking = new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(),
            EditorIcons.SIZE);
        palette = newPalette();
        add(palette, BorderLayout.WEST);
        add(scrollPane, BorderLayout.CENTER);
        bindKeys(keyCondition);
        showDiagram();
    }

    private SketchEditorPalette newPalette() {
        return new SketchEditorPalette(texts,
            this::shapeDropped,
            screenPoint -> shapeDropped(screenPoint, textEditor::startNewTextField), this::toggleTool,
            this::armTool,
            this::putToolsAway, this::toggleFormatPainter, canvas::zoomIn, canvas::zoomOut, this::toggleGridVisible, this::chooseGridWidth,
            () -> copyAndExport.copy(editing.plainScene(), editing.source()),
            () -> copyAndExport.export(editing.plainScene(), editing.source()),
            changeTracking, host.icons(), this::toggleIcon, this::armIcon);
    }

    private void bindKeys(int keyCondition) {
        EditorKeys keys = new EditorKeys(this, keyCondition, textEditor::isEditing, this::showDiagram);
        keys.bindUndoRedo(editing);
        keys.bindDelete(editing::deleteSelected);
        keys.bind(KeyEvent.VK_ENTER, 0, this::editTextOfSelectedShape);
        keys.bindMenuShortcut(KeyEvent.VK_B, () -> editing.changeFormat(shapes -> shapes.setBold(!shapes.allBold())));
        keys.bindMenuShortcut(KeyEvent.VK_I, () -> editing.changeFormat(shapes -> shapes.setItalic(!shapes.allItalic())));
        keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllElements);
        keys.bind(SketchShortcuts.COPY, clipboard::copySelectionOrDiagram);
        keys.bind(SketchShortcuts.CUT, clipboard::cutSelection);
        keys.bind(SketchShortcuts.PASTE, clipboard::paste);
        keys.bind(SketchShortcuts.GROUP, editing::groupSelected);
        keys.bind(SketchShortcuts.UNGROUP, editing::ungroupSelected);
        keys.bind(SketchShortcuts.TO_FRONT, editing::selectedToFront);
        keys.bind(SketchShortcuts.FORWARD, editing::selectedForward);
        keys.bind(SketchShortcuts.BACKWARD, editing::selectedBackward);
        keys.bind(SketchShortcuts.TO_BACK, editing::selectedToBack);
        keys.bindNudging(canvas, editing::canNudge, editing::nudgeSelected, editing::plainNudgeStep,
            editing::shiftNudgeStep);
    }

    /** @return the title of the diagram's editor: its name if the source has one, as an imported diagram may */
    public String title() {
        return editing.diagramName() == null
            ? texts.get("window.title.sketch")
            : texts.get("window.title.sketch") + " - " + editing.diagramName();
    }

    /** Esc puts back what is being dragged first, then puts a tool or the format painter away, then takes the selection
     * away.
     * @return whether it did one of them, false if there was nothing left to do */
    public boolean escape() {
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
            return false;
        }
        return true;
    }

    /** Has the host store the zoom. */
    public void remember() {
        zoom.remember();
    }

    /** Has the zoom stored when the user closes the window with its close button. */
    public void rememberWhenClosing(Window window) {
        zoom.rememberWhenClosing(window);
    }

    @Override
    public void reloadFromHost() {
        if (editing.refreshFromHost()) {
            textEditor.abandon();
        }
        showDiagram();
    }

    /** The profile has changed: the diagram is drawn anew, and the palette offers the icons as they are now. */
    @Override
    public void redrawFromHost() {
        editing.redrawFromHost();
        textEditor.abandon();
        remove(palette);
        palette = newPalette();
        add(palette, BorderLayout.WEST);
        revalidate();
        repaint();
        showDiagram();
    }

    /** Selects the icons which show the stereotype of that name, and shows them: the visible part of the diagram moves if
     * it has to. */
    public void showIconsOfStereotype(String stereotypeName) {
        editing.selectIconsNamed(stereotypeName);
        showDiagram();
        SwingUtilities.invokeLater(this::scrollToSelection);
    }

    /** Selects the links which lead to the diagram with the ID, and shows them: the visible part of the diagram moves if
     * it has to. Nothing changes if the diagram has none. */
    public boolean showLinksToDiagram(String diagramId) {
        if (!editing.selectLinksToDiagram(diagramId)) {
            return false;
        }
        showDiagram();
        SwingUtilities.invokeLater(this::scrollToSelection);
        return true;
    }

    private void scrollToSelection() {
        Rectangle2D area = editing.selectionArea();
        if (area != null) {
            canvas.showArea(area);
        }
    }

    /** @return the zoom and the part of the diagram which is in view */
    @Override
    public EditorViewPort viewPort() {
        return new EditorViewPort(canvas.zoomPercent(), scrollPane.getViewport().getViewPosition());
    }

    /** Zooms and scrolls as the view port says. The scrolling waits until the canvas has its new size. */
    @Override
    public void showViewPort(EditorViewPort viewPort) {
        canvas.setZoomPercent(viewPort.zoomPercent);
        SwingUtilities.invokeLater(() -> scrollPane.getViewport().setViewPosition(viewPort.scrollPosition));
    }

    JScrollPane scrollPane() {
        return scrollPane;
    }

    /** Return edits the text of the selected shape, if one shape is selected. */
    private void editTextOfSelectedShape() {
        AbstractShapeModel_V001 shape = editing.selectedShape();
        if (shape != null && !(shape instanceof IconModel_V001)) {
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

    private void armIcon(String configName) {
        editing.armIcon(configName);
        showDiagram();
    }

    private void toggleIcon(String configName) {
        editing.toggleIcon(configName);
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

    /** @return the tool tips of the diagram: the URL of a link, else what is wrong with an icon */
    private Function<Point2D, String> tipSource() {
        LinkTip linkTip = new LinkTip(editing::linkAt, host::knowsDiagram, texts);
        IconProblemTip iconTip = new IconProblemTip(editing, texts);
        return at -> {
            String link = linkTip.at(at);
            return link != null ? link : iconTip.at(at);
        };
    }

    private void renameSelectedLink() {
        editing.linkEditing().renameSelectedLink(textEditor::startLinkName);
    }

    /** Shows the menu at the point of the diagram: with the selection, if the point or the selection has elements, and
     * with paste if the clipboard has something to paste. */
    private void showContextMenu(Point2D at) {
        boolean hasSelection = editing.selectForMenuAt(at, canvas.toDiagramLength(SketchPointerControl.HIT_PIXELS));
        showDiagram();
        if (!hasSelection && !clipboard.canPaste()) {
            return;
        }
        Rectangle where = canvas.toCanvas(new Rectangle2D.Double(at.getX(), at.getY(), 0, 0));
        if (editing.selectedLink() != null) {
            new LinkContextMenu(editing.linkEditing(), texts, this::renameSelectedLink).show(canvas, where.x, where.y);
            return;
        }
        new SketchContextMenu(editing, clipboard, at, texts, this::chooseStyle, this::chooseLineStyle, this::showDiagram)
            .show(canvas, where.x, where.y);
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
    private ShapeStyleChoice chooseStyle() {
        ShapeFormatting formatting = editing.formattingOfSelection();
        return ShapeStyleDialog.of(this, formatting, formatting.first().style.copy(), host.renderer().changePalette(),
            host.renderer()::previewOf, host.changeSets(), texts).chooseLook();
    }

    private void showDiagram() {
        canvas.setGrid(editing.grid());
        palette.showGridState(editing.grid(), canvas.isGridVisible());
        canvas.setScene(editing.scene());
        canvas.setSelection(editing.selectionMarks());
        palette.showFormatPainterState(editing.isFormatPainterArmed(), editing.canPickUpFormat());
        palette.showToolArmed(editing.armedTool(), editing.armedIconName());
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

    /** Puts a link to each diagram into the diagram at the point on the screen, and selects the last one. Nothing
     * happens if that is not on the visible part of the diagram, or a text is being typed.
     * @return whether the links were put in */
    @Override
    public boolean dropDiagrams(List<HostDiagram> diagrams, Point screenPoint) {
        Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
        if (inDiagram == null || textEditor.isEditing()) {
            return false;
        }
        editing.putLinks(diagrams, inDiagram.x, inDiagram.y);
        showDiagram();
        return true;
    }

    private void shapeDropped(Point screenPoint, BiConsumer<Integer, Integer> create) {
        Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
        if (inDiagram != null) {
            create.accept(inDiagram.x, inDiagram.y);
            showDiagram();
        }
    }
}
