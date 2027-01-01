package classman.diagram.classdiagram.editor;

import classman.diagram.classdiagram.clipboard.ClassDiagramTransferable;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.render.SceneTextArea;
import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.CopyAndExport;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.DropPoint;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.EditorViewPort;
import classman.diagram.common.editor.EmbeddedDiagramEditor;
import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.editor.EditorZoom;
import classman.diagram.common.editor.TextPlaceContextMenu;
import classman.diagram.common.editor.LinkContextMenu;
import classman.diagram.common.editor.LinkTip;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.editor.shape.FreeBoxContextMenu;
import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.editor.shape.ShapeStyleDialog;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.RelationEnd_V001;
import classman.model.v001.shared.RelationType_V001;

import javax.swing.JPanel;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Point;
import java.awt.Rectangle;
import java.awt.Window;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.Collection;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;

/** The editor of a class diagram: palette and canvas with everything which belongs to them. It knows nothing about the
 * window around it, which decides about Esc, the title and the size. Every operation has already been
 * reported to the host when it was completed. */
public class ClassDiagramEditorPanel extends JPanel implements EmbeddedDiagramEditor {
  private final ClassEditorHost host;
  private final DiagramEditing editing;
  private final EditorTexts texts;
  private final DiagramCanvas canvas;
  private final EditorZoom zoom;
  private final JScrollPane scrollPane;
  private final TextEditor textEditor;
  private final EditorPalette palette;
  private final CopyAndExport copyAndExport;

  /** @param keyCondition when the keys of the diagram work, one of the conditions of
   * {@link javax.swing.JComponent#registerKeyboardAction}: in a window of its own for the whole window, embedded
   * only while the focus is inside the panel
   * @throws ClassDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to an element which it doesn't have */
  public ClassDiagramEditorPanel(String source, ClassEditorHost host, int keyCondition)
      throws ClassDiagramParseException {
    super(new BorderLayout());
    this.host = host;
    texts = new EditorTexts(host.locale());
    editing = new DiagramEditing(source, host);
    canvas = new DiagramCanvas(editing.scene());
    canvas.setToolTipSource(new LinkTip(at -> {
      LinkArea area = editing.scene().linkAreaAt(at);
      return area != null ? area.link : null;
    }, host::knowsDiagram, texts)::at);
    zoom = new EditorZoom(canvas, editing.zoomPercent(), editing::rememberZoom);
    textEditor = new TextEditor(canvas, editing, this::showDiagram);
    canvas.setPointerListener(new PointerControl(editing, this::showDiagram, textEditor::start, textEditor::startFreeBox,
      textEditor::startLinkName, this::showContextMenu,
      canvas::toDiagramLength));
    scrollPane = new JScrollPane(canvas);
    copyAndExport = new CopyAndExport(this, texts, canvas, "window.title", ClassDiagramTransferable::of);

    palette = new EditorPalette(texts, this::classDropped,
      screenPoint -> boxDropped(screenPoint, textEditor::startNewNote),
      screenPoint -> boxDropped(screenPoint, this::newFreeBox),
      screenPoint -> boxDropped(screenPoint, textEditor::startNewFreeText), this::freeBoxToolToggled,
      this::freeTextToolToggled, this::relationToolToggled,
      this::relationTypeChosen, this::anchorToolToggled, this::assocClassToolToggled, this::dependencyToolToggled,
      this::formatPainterToggled,
      this::dragSourcePressed, canvas::zoomIn, canvas::zoomOut, this::copyToClipboard,
      this::exportToFile,
      new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(), EditorIcons.SIZE));
    add(palette, BorderLayout.WEST);
    add(scrollPane, BorderLayout.CENTER);
    bindKeys(keyCondition);
  }

  private void bindKeys(int keyCondition) {
    EditorKeys keys = new EditorKeys(this, keyCondition, textEditor::isEditing, this::showDiagram);
    keys.bindUndoRedo(editing);
    keys.bindDelete(editing::deleteSelected);
    keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllBoxes);
    keys.bindMenuShortcut(KeyEvent.VK_B, () -> editing.changeFreeBoxFormat(shapes -> shapes.setBold(!shapes.allBold())));
    keys.bindMenuShortcut(KeyEvent.VK_I, () -> editing.changeFreeBoxFormat(shapes -> shapes.setItalic(!shapes.allItalic())));
    keys.bind(KeyEvent.VK_UP, InputEvent.ALT_DOWN_MASK, () -> editing.moveSelectedMember(-1));
    keys.bind(KeyEvent.VK_DOWN, InputEvent.ALT_DOWN_MASK, () -> editing.moveSelectedMember(1));
    keys.bindNudging(canvas, (dx, dy) -> editing.canNudge(), editing::nudgeSelected);
  }

  private void renameSelectedLink() {
    editing.linkEditing().renameSelectedLink(textEditor::startLinkName);
  }

  /** @return the title of the diagram's editor: its name if the source has one, as an imported diagram may */
  public String title() {
    return editing.diagramName() == null
      ? texts.get("window.title")
      : texts.get("window.title") + " - " + editing.diagramName();
  }

  /** Esc puts a box which is being dragged back first, or stops a connection which is being drawn, then puts the tool
   * away, then takes the selection away.
   * @return whether it did one of them, false if there was nothing left to do */
  public boolean escape() {
    if (editing.cancelDrag()) {
      showDiagram();
    }
    else if (editing.isToolArmed()) {
      editing.disarmTool();
      showDiagram();
    }
    else if (editing.deselectMember()) {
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

  /** Shows what the host holds now, after something outside of the editor has changed it. Nothing happens if the
   * editor has that already. */
  @Override
  public void reloadFromHost() {
    if (editing.refreshFromHost()) {
      textEditor.abandon();
    }
    showDiagram();
  }

  /** Selects the classes and notes with the IDs, after something outside of the editor has put them in the diagram. */
  public void selectBoxesWithIds(Collection<String> boxIds) {
    editing.selectBoxesWithIds(boxIds);
    showDiagram();
  }

  /** Selects the relation, class or note with the ID, and shows it: the visible part of the diagram moves if it has to.
   * @return whether the diagram has it */
  public boolean showElementWithId(String id) {
    return redrawAfterSelecting(editing.selectElementWithId(id));
  }

  /** Selects the links to the diagram with the ID, together if there are several, and shows them.
   * @return whether the diagram has one */
  public boolean showLinksToDiagram(String diagramId) {
    return redrawAfterSelecting(editing.selectLinksToDiagram(diagramId));
  }

  /** Selects the row of the attribute or method with the ID of the class with the ID, and shows it.
   * @return whether the diagram has the class */
  public boolean showMemberWithId(String classId, String memberId) {
    return redrawAfterSelecting(editing.selectMemberWithId(classId, memberId));
  }

  private boolean redrawAfterSelecting(boolean isSelected) {
    showDiagram();
    return isSelected;
  }

  /** Moves the visible part of the diagram so that the selection is in it, as far as it fits. Called when the editor is
   * laid out, which is not yet the case for a diagram which has just been opened. */
  public void scrollToSelection() {
    Rectangle2D area = editing.selectionArea();
    if (area != null) {
      canvas.showArea(area);
    }
  }

  /** Draws the diagram anew from what the host holds, though its source is the same, because what the host knows about
   * the look of its stereotypes has changed. What is being typed is dropped. */
  @Override
  public void redrawFromHost() {
    editing.redrawFromHost();
    textEditor.abandon();
    showDiagram();
  }

  /** Has the host store the zoom. */
  public void remember() {
    zoom.remember();
  }

  /** Has the zoom stored when the user closes the window with its close button. */
  public void rememberWhenClosing(Window window) {
    zoom.rememberWhenClosing(window);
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

  private void showDiagram() {
    canvas.setScene(editing.scene());
    canvas.setSelection(editing.selectionMarks());
    palette.showToolsArmed(editing.isRelationToolArmed() ? editing.armedRelationType() : null,
      editing.isAnchorToolArmed(), editing.isAssocClassToolArmed(), editing.isDependencyToolArmed(),
      editing.isFormatPainterArmed(), editing.canPickUpFormat());
    palette.showFreeBoxToolArmed(editing.isFreeBoxToolArmed(), editing.isFreeTextToolArmed());
    canvas.refreshCursor();
  }

  private void showContextMenu(Point2D at) {
    Rectangle where = canvas.toCanvas(new Rectangle2D.Double(at.getX(), at.getY(), 0, 0));
    RelationEnd_V001 end = editing.endHandleAt(at, canvas.toDiagramLength(PointerControl.HIT_PIXELS));
    JPopupMenu menu;
    SceneTextArea text = editing.movableTextAt(at);
    if (end != null) {
      menu = new LineEndContextMenu(editing, end, texts, stylePickerFor(editing.selectedRelation()),
        this::showDiagram);
    }
    else if (text != null) {
      menu = new TextPlaceContextMenu(editing.hasFixedPlace(text), () -> editing.resetPlace(text), texts,
        this::showDiagram);
    }
    else if (editing.selectedClass() != null) {
      menu = new ClassContextMenu(editing, editing.selectedClass(), textEditor, texts,
        stylePickerFor(editing.selectedClass()), this::showDiagram);
    }
    else if (editing.selectedNote() != null) {
      menu = new NoteContextMenu(editing, editing.selectedNote(), texts, stylePickerFor(editing.selectedNote()),
        this::showDiagram);
    }
    else if (editing.selectedFreeBox() != null) {
      menu = new FreeBoxContextMenu(editing, texts, this::chooseFreeBoxStyle, this::showDiagram);
    }
    else if (editing.selectedLink() != null) {
      menu = new LinkContextMenu(editing.linkEditing(), texts, this::renameSelectedLink);
    }
    else if (editing.canShowDiagramInModel()) {
      menu = new DiagramContextMenu(editing, texts);
    }
    else {
      return;
    }
    if (canvas.isShowing()) {
      menu.show(canvas, where.x, where.y);
    }
  }

  /** Asks the user for the style and the font look of the selected free box.
   * @return null if the user cancels */
  private ShapeStyleChoice chooseFreeBoxStyle() {
    ShapeFormatting formatting = editing.freeBoxFormatting();
    return ShapeStyleDialog.of(this, formatting, formatting.first().style.copy(), host.renderer().changePalette(),
      host.renderer()::freeBoxPreview, host.changeSets(), texts).chooseLook();
  }

  /** @return what asks the user for the style of the element, with the dialog for its kind */
  private UnaryOperator<ElementStyleModel_V001> stylePickerFor(AbstractDiagramElementModel_V001 element) {
    return start -> ClassStyleDialogs.forElement(this, element, start, host.renderer(), host.changeSets(), texts)
      .choose();
  }

  private void relationToolToggled(RelationType_V001 type) {
    editing.toggleRelationTool(type);
    showDiagram();
  }

  private void relationTypeChosen(RelationType_V001 type) {
    editing.armRelationTool(type);
    showDiagram();
  }

  private void formatPainterToggled() {
    editing.toggleFormatPainter();
    showDiagram();
  }

  private void dragSourcePressed() {
    editing.disarmTool();
    showDiagram();
  }

  private void exportToFile() {
    copyAndExport.export(editing.plainScene(), editing.source());
  }

  private void copyToClipboard() {
    copyAndExport.copy(editing.plainScene(), editing.source());
  }

  private void anchorToolToggled() {
    editing.toggleAnchorTool();
    showDiagram();
  }

  private void assocClassToolToggled() {
    editing.toggleAssocClassTool();
    showDiagram();
  }

  private void freeBoxToolToggled() {
    editing.toggleFreeBoxTool();
    showDiagram();
  }

  private void freeTextToolToggled() {
    editing.toggleFreeTextTool();
    showDiagram();
  }

  private void dependencyToolToggled() {
    editing.toggleDependencyTool();
    showDiagram();
  }

  /** @return the point of the diagram, in whole units, which is at the point on the screen, null if that is not on the
   * visible part of the diagram. The panel has to be showing. */
  public Point diagramPointAt(Point screenPoint) {
    return DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
  }

  private void classDropped(ClassKind_V001 kind, Point screenPoint) {
    boxDropped(screenPoint, (x, y) -> textEditor.startNewClass(x, y, kind));
  }

  private void newFreeBox(int x, int y) {
    editing.newFreeBox(x, y);
    showDiagram();
  }

  /** Puts a link to each diagram into the diagram at the point on the screen, and selects the last one.
   * @return whether the point is on the visible part of the diagram */
  @Override
  public boolean dropDiagrams(List<HostDiagram> diagrams, Point screenPoint) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram == null) {
      return false;
    }
    editing.putLinks(diagrams, inDiagram.x, inDiagram.y);
    showDiagram();
    return true;
  }

  /** @param startBox puts the new box at the point of the diagram, in whole units, and starts to type its text */
  private void boxDropped(Point screenPoint, BiConsumer<Integer, Integer> startBox) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram != null) {
      startBox.accept(inDiagram.x, inDiagram.y);
    }
  }
}
