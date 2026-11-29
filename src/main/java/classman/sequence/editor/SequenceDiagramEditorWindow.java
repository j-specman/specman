package classman.sequence.editor;

import classman.editor.DiagramCanvas;
import classman.editor.EditorIcons;
import classman.editor.EditorTexts;
import classman.editor.WindowPlacement;
import classman.sequence.model.v001.io.SequenceDiagramParseException;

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

  private final SequenceDiagramEditing editing;
  private final DiagramCanvas canvas;

  /** @throws SequenceDiagramParseException if the source has a syntax error
   * @throws IllegalArgumentException if the diagram refers to a lifeline which it doesn't have */
  public SequenceDiagramEditorWindow(Component owner, String source, SequenceEditorHost host)
      throws SequenceDiagramParseException {
    super(SwingUtilities.getWindowAncestor(owner), ModalityType.APPLICATION_MODAL);
    setIconImages(EditorIcons.logoImages());
    EditorTexts texts = new EditorTexts(host.locale());
    editing = new SequenceDiagramEditing(source, host);
    setTitle(editing.diagramName() == null
      ? texts.get("window.title.sequence")
      : texts.get("window.title.sequence") + " - " + editing.diagramName());
    canvas = new DiagramCanvas(editing.scene());
    canvas.setPointerListener(new SequencePointerControl(editing, this::showDiagram, canvas::toDiagramLength));
    JScrollPane scrollPane = new JScrollPane(canvas);
    getContentPane().add(scrollPane, BorderLayout.CENTER);

    pack();
    setSize(Math.max(MIN_WIDTH, getWidth()), Math.max(MIN_HEIGHT, getHeight()));
    getRootPane().registerKeyboardAction(e -> escape(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
      JComponent.WHEN_IN_FOCUSED_WINDOW);
    bindKey(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK, editing::undo);
    bindKey(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK, editing::redo);
    bindKey(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, editing::redo);
    WindowPlacement.placeNear(this, owner, scrollPane);
  }

  /** Esc puts a lifeline which is being dragged back first, then takes the selection away, and leaves the editor if
   * there is none. */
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
    canvas.setScene(editing.scene());
    canvas.setSelection(editing.selectionMarks());
    canvas.refreshCursor();
  }

  /** Runs the operation on the key and shows the diagram as it is afterwards. */
  private void bindKey(int keyCode, int modifiers, Runnable operation) {
    getRootPane().registerKeyboardAction(e -> {
      operation.run();
      showDiagram();
    }, KeyStroke.getKeyStroke(keyCode, modifiers), JComponent.WHEN_IN_FOCUSED_WINDOW);
  }
}
