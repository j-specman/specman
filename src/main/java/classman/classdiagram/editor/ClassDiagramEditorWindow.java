package classman.classdiagram.editor;

import classman.common.editor.ChangeTrackingControls;
import classman.common.editor.DiagramCanvas;
import classman.common.editor.DropPoint;
import classman.common.editor.EditorIcons;
import classman.common.editor.EditorKeys;
import classman.common.editor.DiagramExporter;
import classman.common.editor.EditorTexts;
import classman.common.editor.ExportFileChooser;
import classman.common.editor.TextPlaceContextMenu;
import classman.common.editor.WindowPlacement;
import classman.classdiagram.clipboard.ClassDiagramClipboardContent;
import classman.classdiagram.clipboard.ClassDiagramTransferable;
import classman.common.model.v001.AbstractDiagramElementModel_V001;
import classman.classdiagram.model.v001.ClassKind_V001;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.common.model.v001.RelationEnd_V001;
import classman.classdiagram.model.v001.RelationType_V001;
import classman.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.common.render.SceneBitmap;
import classman.classdiagram.render.SceneTextArea;

import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.JViewport;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.Toolkit;
import java.awt.Point;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.io.File;
import java.io.IOException;
import java.util.function.BiConsumer;
import java.util.function.UnaryOperator;
import java.awt.geom.Rectangle2D;

/** The window in which a class diagram is edited. It is modal: While it is open the rest of the application can't
 * be operated, so nothing else changes the diagram. Esc and closing the window leave the editor, every operation has
 * already been reported to the host when it was completed. */
public class ClassDiagramEditorWindow extends JDialog {
  private final ClassEditorHost host;
  private final DiagramEditing editing;
  private final EditorTexts texts;
  private final DiagramCanvas canvas;
  private final JScrollPane scrollPane;
  private final TextEditor textEditor;
  private final EditorPalette palette;

  /** @throws ClassDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to an element which it doesn't have */
  public ClassDiagramEditorWindow(Component owner, String source, ClassEditorHost host) throws ClassDiagramParseException {
    super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
    setIconImages(EditorIcons.logoImages());
    this.host = host;
    texts = new EditorTexts(host.locale());
    editing = new DiagramEditing(source, host);
    setTitle(editing.diagramName() == null
      ? texts.get("window.title")
      : texts.get("window.title") + " - " + editing.diagramName());
    canvas = new DiagramCanvas(editing.scene());
    textEditor = new TextEditor(canvas, editing, this::showDiagram);
    canvas.setPointerListener(new PointerControl(editing, this::showDiagram, textEditor::start, this::showContextMenu,
      canvas::toDiagramLength));
    scrollPane = new JScrollPane(canvas);

    palette = new EditorPalette(texts, this::classDropped,
      screenPoint -> boxDropped(screenPoint, textEditor::startNewNote), this::relationToolToggled,
      this::relationTypeChosen, this::anchorToolToggled, this::assocClassToolToggled, this::dependencyToolToggled,
      this::formatPainterToggled,
      this::dragSourcePressed, canvas::zoomIn, canvas::zoomOut, this::copyToClipboard,
      this::exportToFile,
      new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(), EditorIcons.SIZE));
    getContentPane().add(palette, BorderLayout.WEST);
    getContentPane().add(scrollPane, BorderLayout.CENTER);

    pack();
    setSize(Math.max(WindowPlacement.MIN_EDITOR_WIDTH, getWidth()),
      Math.max(WindowPlacement.MIN_EDITOR_HEIGHT, getHeight()));
    EditorKeys keys = new EditorKeys(getRootPane(), textEditor::isEditing, this::showDiagram);
    keys.bindEscape(this::escape);
    keys.bindUndoRedo(editing);
    keys.bindDelete(editing::deleteSelected);
    keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllBoxes);
    keys.bind(KeyEvent.VK_UP, InputEvent.ALT_DOWN_MASK, () -> editing.moveSelectedMember(-1));
    keys.bind(KeyEvent.VK_DOWN, InputEvent.ALT_DOWN_MASK, () -> editing.moveSelectedMember(1));
    keys.bindNudging(canvas, (dx, dy) -> editing.canNudge(), editing::nudgeSelected);
    WindowPlacement.placeNear(this, owner, scrollPane);
  }

  /** Esc puts a box which is being dragged back first, or stops a connection which is being drawn, then puts the tool
   * away, then takes the selection away, and leaves the editor if there is none. */
  private void escape() {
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
      dispose();
    }
  }

  private void showDiagram() {
    canvas.setScene(editing.scene());
    canvas.setSelection(editing.selectionMarks());
    palette.showToolsArmed(editing.isRelationToolArmed() ? editing.armedRelationType() : null,
      editing.isAnchorToolArmed(), editing.isAssocClassToolArmed(), editing.isDependencyToolArmed(),
      editing.isFormatPainterArmed(), editing.canPickUpFormat());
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
    else {
      menu = new NoteContextMenu(editing, editing.selectedNote(), texts, stylePickerFor(editing.selectedNote()),
        this::showDiagram);
    }
    if (canvas.isShowing()) {
      menu.show(canvas, where.x, where.y);
    }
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

  /** Asks for a file and writes the diagram to it in the zoom which is set now, without the marks of the editing. */
  private void exportToFile() {
    ExportFileChooser chooser = new ExportFileChooser(texts);
    File file = chooser.choose(this);
    if (file == null) {
      return;
    }
    try {
      new DiagramExporter(editing.plainScene(), canvas.zoom(), editing.source()).write(chooser.format(), file);
    }
    catch (IOException problem) {
      JOptionPane.showMessageDialog(this, texts.get("export.failed") + "\n" + problem.getMessage(),
        texts.get("export.title"), JOptionPane.ERROR_MESSAGE);
    }
  }

  /** Puts the diagram on the clipboard in the zoom which is set now, without the marks of the editing: as a picture,
   * and as source for pasting it as a diagram. */
  private void copyToClipboard() {
    try {
      Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
        new ClassDiagramTransferable(new ClassDiagramClipboardContent(editing.source()),
          SceneBitmap.of(editing.plainScene(), canvas.zoom())), null);
    }
    catch (IllegalStateException clipboardIsBusy) {
      JOptionPane.showMessageDialog(this, texts.get("copy.failed"), texts.get("window.title"),
        JOptionPane.ERROR_MESSAGE);
    }
  }

  private void anchorToolToggled() {
    editing.toggleAnchorTool();
    showDiagram();
  }

  private void assocClassToolToggled() {
    editing.toggleAssocClassTool();
    showDiagram();
  }

  private void dependencyToolToggled() {
    editing.toggleDependencyTool();
    showDiagram();
  }

  private void classDropped(ClassKind_V001 kind, Point screenPoint) {
    boxDropped(screenPoint, (x, y) -> textEditor.startNewClass(x, y, kind));
  }

  /** @param startBox puts the new box at the point of the diagram, in whole units, and starts to type its text */
  private void boxDropped(Point screenPoint, BiConsumer<Integer, Integer> startBox) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram != null) {
      startBox.accept(inDiagram.x, inDiagram.y);
    }
  }
}
