package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.ChangeTrackingControls;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.editor.EditorKeys;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.EditorZoom;
import classman.diagram.common.editor.TextPlaceContextMenu;
import classman.diagram.common.editor.WindowPlacement;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.RelationEnd_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.OperandModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;

import javax.swing.JDialog;
import javax.swing.JPopupMenu;
import javax.swing.JScrollPane;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Rectangle;
import java.awt.event.KeyEvent;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;

/** The window in which a sequence diagram is edited. It is modal: While it is open the rest of the application can't
 * be operated, so nothing else changes the diagram. Esc and closing the window leave the editor, every operation has
 * already been reported to the host when it was completed. */
public class SequenceDiagramEditorWindow extends JDialog {
  private final SequenceEditorHost host;
  private final EditorTexts texts;
  private final SequenceDiagramEditing editing;
  private final DiagramCanvas canvas;
  private final EditorZoom zoom;
  private final SequenceTextEditor textEditor;
  private final SequencePalette palette;
  private final JScrollPane scrollPane;

  /** @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditorWindow(Component owner, String source, SequenceEditorHost host)
      throws SequenceDiagramParseException {
    super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
    setIconImages(EditorIcons.logoImages());
    this.host = host;
    texts = new EditorTexts(host.locale());
    editing = new SequenceDiagramEditing(source, host);
    setTitle(editing.diagramName() == null
      ? texts.get("window.title.sequence")
      : texts.get("window.title.sequence") + " - " + editing.diagramName());
    canvas = new DiagramCanvas(editing.scene());
    zoom = new EditorZoom(canvas, editing.zoomPercent(), editing::rememberZoom);
    canvas.growBeyondOrigin();
    textEditor = new SequenceTextEditor(canvas, editing, this::showDiagram);
    canvas.setPointerListener(new SequencePointerControl(editing, this::showDiagram, this::typeTextOfNewMessage,
      message -> textEditor.start(message, false), textEditor::startNote, textEditor::startLifelineName,
      textEditor::startLifelineType,
      textEditor::startStereotype,
      tag -> textEditor.startTaggedValue(editing.selectedLifeline(), tag), textEditor::startFragmentText,
      this::showContextMenu,
      canvas::toDiagramLength));
    scrollPane = new JScrollPane(canvas);
    palette = new SequencePalette(texts,
      new SequencePaletteActions(editing, canvas, scrollPane, textEditor, texts, this, this::showDiagram),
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
    keys.bindMenuShortcut(KeyEvent.VK_A, editing::selectAllElements);
    keys.bindNudging(canvas, editing::canNudge, editing::nudgeSelected);
    zoom.rememberWhenClosing(this);
    WindowPlacement.placeNear(this, owner, scrollPane);
  }

  @Override
  public void dispose() {
    zoom.remember();
    super.dispose();
  }

  /** Esc puts a lifeline which is being dragged back first, or stops a message which is being drawn, then puts the tool
   * away, then takes the selection away, and leaves the editor if there is none. */
  private void escape() {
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
      dispose();
    }
  }

  private void showDiagram() {
    canvas.setScene(editing.scene());
    canvas.setSelection(editing.selectionMarks());
    palette.showToolArmed(editing.armedMessageKind(), editing.armedSpecialTool(), editing.armedFragmentOperator(),
      editing.isAnchorToolArmed(), editing.isFormatPainterArmed(), editing.canPickUpFormat());
    canvas.refreshCursor();
  }

  /** Shows the menu of the end handle of the selected anchor line if the point is on one, else the menu of the selected
   * note or lifeline, at the point of the diagram. */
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
    else if (editing.selectedNote() != null) {
      menu = new NoteContextMenu(editing, editing.selectedNote(), texts, this::chooseNoteStyle, this::showDiagram);
    }
    else if (editing.selectedFragment() != null) {
      menu = new FragmentContextMenu(editing, editing.selectedFragment(), at, textEditor, texts,
        start -> chooseFragmentStyle(editing.selectedFragment(), start), this::showDiagram);
    }
    else {
      LifelineModel_V001 lifeline = editing.selectedLifeline();
      menu = new LifelineContextMenu(editing, lifeline, textEditor, texts,
        start -> chooseLifelineStyle(lifeline, start), this::showDiagram);
    }
    menu.show(canvas, where.x, where.y);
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

  /** Lets the user type the text of the message which has just been drawn, at once. */
  private void typeTextOfNewMessage() {
    textEditor.start(editing.pendingMessageArea(), true);
  }
}
