package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.EditorViewPort;
import classman.diagram.common.editor.EmbeddedDiagramEditor;
import classman.diagram.common.editor.EditorZoom;
import classman.diagram.common.editor.HostClass;
import classman.diagram.common.editor.HostClassDialog;
import classman.diagram.common.editor.HostDiagram;
import classman.diagram.common.editor.LinkContextMenu;
import classman.diagram.common.editor.LinkTip;
import classman.diagram.common.editor.DropPoint;
import classman.diagram.common.editor.TextPlaceContextMenu;
import classman.diagram.common.editor.shape.FreeBoxContextMenu;
import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.common.editor.shape.ShapeFormatting;
import classman.diagram.common.editor.shape.ShapeStyleChoice;
import classman.diagram.common.editor.shape.ShapeStyleDialog;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.RelationEnd_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;

import javax.swing.JPanel;
import javax.swing.JPopupMenu;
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

/** The editor of a sequence diagram: palette and canvas with everything which belongs to them. It knows nothing about
 * the window around it, which decides about Esc, the title and the size. Every operation has already been reported to
 * the host when it was completed. */
public class SequenceDiagramEditorPanel extends JPanel implements EmbeddedDiagramEditor {
  private final SequenceEditorHost host;
  private final EditorTexts texts;
  private final SequenceDiagramEditing editing;
  private final DiagramCanvas canvas;
  private final EditorZoom zoom;
  private final SequenceTextEditor textEditor;
  private final SequencePalette palette;
  private final JScrollPane scrollPane;

  /** @param keyCondition when the keys of the diagram work, one of the conditions of
   * {@link javax.swing.JComponent#registerKeyboardAction}: in a window of its own for the whole window, embedded
   * only while the focus is inside the panel
   * @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditorPanel(String source, SequenceEditorHost host, int keyCondition)
      throws SequenceDiagramParseException {
    super(new BorderLayout());
    this.host = host;
    texts = new EditorTexts(host.locale());
    editing = new SequenceDiagramEditing(source, host);
    canvas = new DiagramCanvas(editing.scene());
    canvas.setToolTipSource(new LinkTip(at -> editing.linkAt(at), host::knowsDiagram, texts)::at);
    zoom = new EditorZoom(canvas, editing.zoomPercent(), editing::rememberZoom);
    canvas.growBeyondOrigin();
    textEditor = new SequenceTextEditor(canvas, editing, this::showDiagram);
    canvas.setPointerListener(new SequencePointerControl(editing, this::showDiagram, this::typeTextOfNewMessage,
      message -> textEditor.start(message, false), textEditor::startNote, textEditor::startLifelineName,
      textEditor::startLifelineType,
      textEditor::startStereotype,
      tag -> textEditor.startTaggedValue(editing.selectedLifeline(), tag), textEditor::startFragmentText,
      textEditor::startFreeBox, textEditor::startLinkName,
      this::showContextMenu,
      canvas::toDiagramLength));
    scrollPane = new JScrollPane(canvas);
    palette = new SequencePalette(texts,
      new SequencePaletteActions(editing, canvas, scrollPane, textEditor, texts, this, this::showDiagram),
      new ChangeTrackingControls(texts, host, host.changeSets(), host.renderer().changePalette(), EditorIcons.SIZE));
    add(palette, BorderLayout.WEST);
    add(scrollPane, BorderLayout.CENTER);
    bindKeys(keyCondition);
  }

  private void bindKeys(int keyCondition) {
    EditorKeys keys = new EditorKeys(this, keyCondition, textEditor::isEditing, this::showDiagram);
    keys.bindUndoRedo(editing);
    keys.bindDelete(editing::deleteSelected);
    keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllElements);
    keys.bindMenuShortcut(KeyEvent.VK_B, () -> editing.changeFreeBoxFormat(shapes -> shapes.setBold(!shapes.allBold())));
    keys.bindMenuShortcut(KeyEvent.VK_I,
      () -> editing.changeFreeBoxFormat(shapes -> shapes.setItalic(!shapes.allItalic())));
    keys.bindNudging(canvas, editing::canNudge, editing::nudgeSelected);
  }

  /** @return the title of the diagram's editor: its name if the source has one, as an imported diagram may */
  public String title() {
    return editing.diagramName() == null
      ? texts.get("window.title.sequence")
      : texts.get("window.title.sequence") + " - " + editing.diagramName();
  }

  /** Esc puts a lifeline which is being dragged back first, or stops a message which is being drawn, then puts the tool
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

  @Override
  public void reloadFromHost() {
    if (editing.refreshFromHost()) {
      textEditor.abandon();
    }
    showDiagram();
  }

  @Override
  public void redrawFromHost() {
    editing.redrawFromHost();
    textEditor.abandon();
    showDiagram();
  }

  /** Selects the lifelines whose type is the class with the ID, and shows them: the visible part of the diagram moves
   * if it has to. */
  public void showLifelinesOfType(String classId) {
    editing.selectLifelinesOfType(classId);
    showDiagram();
    SwingUtilities.invokeLater(this::scrollToSelection);
  }

  /** Selects the lifelines and fragments which have the text as stereotype, and shows them. */
  public void showUsersOfStereotype(String stereotypeText) {
    editing.selectUsersOfStereotype(stereotypeText);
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

  /** Moves the visible part of the diagram so that the selection is in it, as far as it fits. Called when the editor is
   * laid out, which is not yet the case for a diagram which has just been opened. */
  private void scrollToSelection() {
    Rectangle2D area = editing.selectionArea();
    if (area != null) {
      canvas.showArea(area);
    }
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
    palette.showToolArmed(editing.armedMessageKind(), editing.armedSpecialTool(), editing.armedFragmentOperator(),
      editing.isAnchorToolArmed(), editing.isFormatPainterArmed(), editing.canPickUpFormat());
    palette.showFreeBoxToolArmed(editing.armedFreeBoxTool() == FreeBoxTool.BOX,
      editing.armedFreeBoxTool() == FreeBoxTool.TEXT);
    canvas.refreshCursor();
  }

  /** Shows the menu of the end handle of the selected anchor line if the point is on one, else the menu of the selected
   * note, fragment or lifeline, or the menu of the diagram if nothing is selected, at the point of the diagram. */
  private void showContextMenu(Point2D at) {
    Rectangle where = canvas.toCanvas(new Rectangle2D.Double(at.getX(), at.getY(), 0, 0));
    RelationEnd_V001 end = editing.endHandleAt(at, canvas.toDiagramLength(SequencePointerControl.HIT_PIXELS));
    JPopupMenu menu;
    if (end != null) {
      menu = new AnchorLineEndContextMenu(editing, end, texts, this::showDiagram);
    }
    else if (editing.movableMessageTextAt(at) != null) {
      MessageModel_V001 message = editing.selectedMessage();
      menu = new TextPlaceContextMenu(editing.hasFixedTextPlace(message), () -> editing.resetTextPlace(message), texts,
        this::showDiagram);
    }
    else if (editing.movableGuardAt(at) != null) {
      OperandModel_V001 operand = editing.movableGuardAt(at).operand;
      menu = new TextPlaceContextMenu(editing.hasFixedGuardPlace(operand), () -> editing.resetGuardPlace(operand), texts,
        this::showDiagram);
    }
    else if (editing.selectedLink() != null) {
      menu = new LinkContextMenu(editing.linkEditing(), texts, this::renameSelectedLink);
    }
    else if (editing.selectedNote() != null) {
      menu = new NoteContextMenu(editing, editing.selectedNote(), texts, this::chooseNoteStyle, this::showDiagram);
    }
    else if (editing.selectedFreeBox() != null) {
      menu = new FreeBoxContextMenu(editing, texts, this::chooseFreeBoxStyle, this::showDiagram);
    }
    else if (editing.selectedFragment() != null) {
      menu = new FragmentContextMenu(editing, editing.selectedFragment(), at, textEditor, texts,
        start -> chooseFragmentStyle(editing.selectedFragment(), start), this::showDiagram);
    }
    else if (editing.selectedLifeline() != null) {
      LifelineModel_V001 lifeline = editing.selectedLifeline();
      menu = new LifelineContextMenu(editing, lifeline, textEditor, texts,
        start -> chooseLifelineStyle(lifeline, start), this::chooseTypeFromModel, this::showDiagram);
    }
    else {
      menu = new SequenceDiagramContextMenu(editing, texts);
    }
    if (canvas.isShowing()) {
      menu.show(canvas, where.x, where.y);
    }
  }

  private void renameSelectedLink() {
    editing.linkEditing().renameSelectedLink(textEditor::startLinkName);
  }

  /** Asks the user for the style and the font look of the selected free box.
   * @return null if the user cancels */
  private ShapeStyleChoice chooseFreeBoxStyle() {
    ShapeFormatting formatting = editing.freeBoxFormatting();
    return ShapeStyleDialog.of(this, formatting, formatting.first().style.copy(), host.renderer().changePalette(),
      host.renderer()::freeBoxPreview, host.changeSets(), texts).chooseLook();
  }

  /** Asks the user for the style of a note, starting from the given one. @return null if the user cancels */
  private ElementStyleModel_V001 chooseNoteStyle(ElementStyleModel_V001 start) {
    return SequenceStyleDialogs.forNote(this, start, host.renderer(), host.changeSets(), texts).choose();
  }

  /** Asks the user for the style of a fragment, starting from the given one. @return null if the user cancels */
  private ElementStyleModel_V001 chooseFragmentStyle(FragmentModel_V001 fragment, ElementStyleModel_V001 start) {
    return SequenceStyleDialogs.forFragment(this, fragment, start, host.renderer(), host.changeSets(), texts).choose();
  }

  /** Asks the user for the style of the lifeline, starting from the given one. @return null if the user cancels */
  private ElementStyleModel_V001 chooseLifelineStyle(LifelineModel_V001 lifeline, ElementStyleModel_V001 start) {
    return SequenceStyleDialogs.forLifeline(this, lifeline, start, host.renderer(), host.changeSets(), texts)
      .choose();
  }

  /** Lets the user choose a class of the host as the type of the lifeline, and gives it the type. */
  private void chooseTypeFromModel(LifelineModel_V001 lifeline) {
    HostClass chosen = new HostClassDialog(SwingUtilities.getWindowAncestor(this), editing.classesOfHost(), texts)
      .choose();
    if (chosen != null) {
      editing.setTypeFromHostClass(lifeline, chosen);
      showDiagram();
    }
  }

  /** @return the point of the diagram, in whole units, which is at the point on the screen, null if that is not on the
   * visible part of the diagram. The panel has to be showing. */
  public Point diagramPointAt(Point screenPoint) {
    return DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
  }

  /** Puts a lifeline for the first class into the diagram at the point on the screen and lets the user type its name at
   * once, then the same for the other classes, see {@link SequenceTextEditor#startNewLifelinesOfClasses}. Nothing
   * happens if that is not on the visible part of the diagram, or a text is being typed.
   * @return whether the first lifeline was put in */
  public boolean dropClasses(List<HostClass> classes, Point screenPoint) {
    Point inDiagram = diagramPointAt(screenPoint);
    if (inDiagram == null || classes.isEmpty() || textEditor.isEditing()) {
      return false;
    }
    textEditor.startNewLifelinesOfClasses(inDiagram.x, classes);
    return true;
  }

  /** Puts a link to each diagram into the diagram at the point on the screen, and selects the last one. Nothing
   * happens if that is not on the visible part of the diagram, or a text is being typed.
   * @return whether the links were put in */
  @Override
  public boolean dropDiagrams(List<HostDiagram> diagrams, Point screenPoint) {
    Point inDiagram = diagramPointAt(screenPoint);
    if (inDiagram == null || textEditor.isEditing()) {
      return false;
    }
    editing.putLinks(diagrams, inDiagram.x, inDiagram.y);
    showDiagram();
    return true;
  }

  /** Lets the user type the text of the message which has just been drawn, at once. */
  private void typeTextOfNewMessage() {
    textEditor.start(editing.pendingMessageArea(), true);
  }
}
