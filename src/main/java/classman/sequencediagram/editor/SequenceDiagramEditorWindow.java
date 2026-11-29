package classman.sequencediagram.editor;

import classman.classdiagram.editor.DiagramCanvas;
import classman.classdiagram.editor.EditorIcons;
import classman.classdiagram.editor.EditorTexts;
import classman.classdiagram.editor.WindowPlacement;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;

import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JScrollPane;
import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/** The window in which a sequence diagram is edited. It is modal: While it is open the rest of the application can't
 * be operated, so nothing else changes the diagram. Esc and closing the window leave the editor, every operation has
 * already been reported to the host when it was completed. */
public class SequenceDiagramEditorWindow extends JDialog {
  private static final int MIN_WIDTH = 700;
  private static final int MIN_HEIGHT = 450;

  private final EditorTexts texts;
  private final SequenceDiagramEditing editing;
  private final DiagramCanvas canvas;
  private final SequenceTextEditor textEditor;
  private final SequencePalette palette;

  /** @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditorWindow(Component owner, String source, SequenceEditorHost host)
      throws SequenceDiagramParseException {
    super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
    setIconImages(EditorIcons.logoImages());
    texts = new EditorTexts(host.locale());
    editing = new SequenceDiagramEditing(source, host);
    setTitle(editing.diagramName() == null
      ? texts.get("window.title.sequence")
      : texts.get("window.title.sequence") + " - " + editing.diagramName());
    canvas = new DiagramCanvas(editing.scene());
    textEditor = new SequenceTextEditor(canvas, editing, this::showDiagram);
    canvas.setPointerListener(new SequencePointerControl(editing, this::showDiagram, this::typeTextOfNewMessage,
      message -> textEditor.start(message, false),
      canvas::toDiagramLength));
    JScrollPane scrollPane = new JScrollPane(canvas);
    palette = new SequencePalette(texts, this::messageToolToggled);
    getContentPane().add(palette, BorderLayout.WEST);
    getContentPane().add(scrollPane, BorderLayout.CENTER);

    pack();
    setSize(Math.max(MIN_WIDTH, getWidth()), Math.max(MIN_HEIGHT, getHeight()));
    getRootPane().registerKeyboardAction(e -> escape(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
      JComponent.WHEN_IN_FOCUSED_WINDOW);
    bindKey(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK, editing::undo);
    bindKey(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK, editing::redo);
    bindKey(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, editing::redo);
    bindKey(KeyEvent.VK_DELETE, 0, editing::deleteSelected);
    WindowPlacement.placeNear(this, owner, scrollPane);
  }

  /** Esc puts a lifeline which is being dragged back first, or stops a message which is being drawn, then puts the tool
   * away, then takes the selection away, and leaves the editor if there is none. */
  private void escape() {
    if (editing.cancelDrag()) {
      showDiagram();
    }
    else if (editing.isMessageToolArmed()) {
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
    palette.showToolArmed(editing.armedMessageKind());
    canvas.refreshCursor();
  }

  private void messageToolToggled(MessageKind_V001 kind) {
    editing.toggleMessageTool(kind);
    showDiagram();
  }

  /** Lets the user type the text of the message which has just been drawn, at once. */
  private void typeTextOfNewMessage() {
    textEditor.start(editing.pendingMessageArea(), true);
  }

  /** Runs the operation on the key and shows the diagram as it is afterwards. While a text is typed, the keys belong to
   * the text field. */
  private void bindKey(int keyCode, int modifiers, Runnable operation) {
    getRootPane().registerKeyboardAction(e -> {
      if (!textEditor.isEditing()) {
        operation.run();
        showDiagram();
      }
    }, KeyStroke.getKeyStroke(keyCode, modifiers), JComponent.WHEN_IN_FOCUSED_WINDOW);
  }
}
