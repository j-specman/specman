package classman.common.editor;

import javax.swing.JComponent;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.BooleanSupplier;

/** The keys of a diagram editor window which every form has: what they run, and that the diagram is shown as it is
 * afterwards. While a text is typed, the keys belong to the text field. */
public class EditorKeys {
  private final JRootPane rootPane;
  private final BooleanSupplier isTextTyped;
  private final Runnable showDiagram;

  /** @param isTextTyped tells whether a text is being typed, so that the keys are left to the text field
   * @param showDiagram shows the diagram and the selection as the editing has them now */
  public EditorKeys(JRootPane rootPane, BooleanSupplier isTextTyped, Runnable showDiagram) {
    this.rootPane = rootPane;
    this.isTextTyped = isTextTyped;
    this.showDiagram = showDiagram;
  }

  /** Binds Esc to the operation, which shows the diagram itself where it has to. It also works while a text is typed. */
  public void bindEscape(Runnable escape) {
    rootPane.registerKeyboardAction(e -> escape.run(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
      JComponent.WHEN_IN_FOCUSED_WINDOW);
  }

  /** Binds Ctrl+Z to undo, and Ctrl+Y and Ctrl+Shift+Z to redo. */
  public void bindUndoRedo(AbstractDiagramEditing<?> editing) {
    bind(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK, editing::undo);
    bind(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK, editing::redo);
    bind(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK, editing::redo);
  }

  /** Runs the operation on the key and shows the diagram as it is afterwards. */
  public void bind(int keyCode, int modifiers, Runnable operation) {
    rootPane.registerKeyboardAction(e -> {
      if (!isTextTyped.getAsBoolean()) {
        operation.run();
        showDiagram.run();
      }
    }, KeyStroke.getKeyStroke(keyCode, modifiers), JComponent.WHEN_IN_FOCUSED_WINDOW);
  }
}
