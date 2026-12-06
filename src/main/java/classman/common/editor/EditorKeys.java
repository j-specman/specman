package classman.common.editor;

import javax.swing.JComponent;
import javax.swing.JRootPane;
import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;

/** The keys of a diagram editor window which every form has: what they run, and that the diagram is shown as it is
 * afterwards. While a text is typed, the keys belong to the text field. */
public class EditorKeys {
  /** How far an arrow key moves the selection, in units of the diagram. */
  public static final int NUDGE_STEP = 1;
  /** How far an arrow key moves it with Shift. */
  public static final int BIG_NUDGE_STEP = 10;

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

  /** Binds the arrow keys to moving the selection, by {@link #NUDGE_STEP} with the key alone and by
   * {@link #BIG_NUDGE_STEP} with Shift. A key which the selection can't use is left to the scroll pane around the canvas.
   * It is bound to the canvas, because there the scroll pane's own arrow keys would win over the window's.
   * @param canNudge tells whether the selection can be moved by the distance (dx, dy)
   * @param nudge moves the selection by the distance */
  public void bindNudging(JComponent canvas, BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge) {
    bindNudgeKey(canvas, KeyEvent.VK_LEFT, -1, 0, canNudge, nudge);
    bindNudgeKey(canvas, KeyEvent.VK_RIGHT, 1, 0, canNudge, nudge);
    bindNudgeKey(canvas, KeyEvent.VK_UP, 0, -1, canNudge, nudge);
    bindNudgeKey(canvas, KeyEvent.VK_DOWN, 0, 1, canNudge, nudge);
  }

  private void bindNudgeKey(JComponent canvas, int keyCode, int directionX, int directionY,
                            BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge) {
    bindNudgeKey(canvas, keyCode, 0, NUDGE_STEP, directionX, directionY, canNudge, nudge);
    bindNudgeKey(canvas, keyCode, InputEvent.SHIFT_DOWN_MASK, BIG_NUDGE_STEP, directionX, directionY, canNudge, nudge);
  }

  private void bindNudgeKey(JComponent canvas, int keyCode, int modifiers, int step, int directionX, int directionY,
                            BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge) {
    int dx = directionX * step;
    int dy = directionY * step;
    String name = "nudge " + keyCode + " " + modifiers;
    canvas.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keyCode, modifiers), name);
    canvas.getActionMap().put(name, new NudgeAction(dx, dy, canNudge, nudge, showDiagram));
  }
}
