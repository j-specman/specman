package classman.diagram.common.editor;

import javax.swing.JComponent;
import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.util.function.BiConsumer;
import java.util.function.BiPredicate;
import java.util.function.BooleanSupplier;
import java.util.function.IntSupplier;

import static common.input.UiInputConventions.deleteKeyStrokes;
import static common.input.UiInputConventions.menuShortcutMask;
import static common.input.UiInputConventions.redoKeyStrokes;

/** The keys of a diagram editor window which every form has: what they run, and that the diagram is shown as it is
 * afterwards. While a text is typed, the keys belong to the text field. */
public class EditorKeys {
  /** How far an arrow key moves the selection, in units of the diagram. */
  public static final int NUDGE_STEP = 1;
  /** How far an arrow key moves it with Shift. */
  public static final int BIG_NUDGE_STEP = 10;

  private final JComponent keyHolder;
  private final int condition;
  private final BooleanSupplier isTextTyped;
  private final Runnable showDiagram;

  /** The keys work while the focus is anywhere in the window of the holder.
   * @param isTextTyped tells whether a text is being typed, so that the keys are left to the text field
   * @param showDiagram shows the diagram and the selection as the editing has them now */
  public EditorKeys(JComponent keyHolder, BooleanSupplier isTextTyped, Runnable showDiagram) {
    this(keyHolder, JComponent.WHEN_IN_FOCUSED_WINDOW, isTextTyped, showDiagram);
  }

  /** @param condition when the keys work, as in {@link JComponent#registerKeyboardAction}: for the whole window of the
   * holder, or only while the focus is inside the holder (WHEN_ANCESTOR_OF_FOCUSED_COMPONENT) */
  public EditorKeys(JComponent keyHolder, int condition, BooleanSupplier isTextTyped, Runnable showDiagram) {
    this.keyHolder = keyHolder;
    this.condition = condition;
    this.isTextTyped = isTextTyped;
    this.showDiagram = showDiagram;
  }

  /** Binds Esc to the operation, which shows the diagram itself where it has to. It also works while a text is typed. */
  public void bindEscape(Runnable escape) {
    keyHolder.registerKeyboardAction(e -> escape.run(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), condition);
  }

  /** Binds undo (Cmd+Z on macOS, Ctrl+Z elsewhere) and redo (Cmd+Shift+Z on macOS, Ctrl+Y and Ctrl+Shift+Z elsewhere). */
  public void bindUndoRedo(AbstractDiagramEditing<?> editing) {
    bindUndoRedo(editing::undo, editing::redo);
  }

  /** As {@link #bindUndoRedo(AbstractDiagramEditing)}, for operations which are not those of an editing. */
  public void bindUndoRedo(Runnable undo, Runnable redo) {
    bindMenuShortcut(KeyEvent.VK_Z, undo);
    for (KeyStroke redoKey : redoKeyStrokes()) {
      bind(redoKey, redo);
    }
  }

  /** Binds both Delete and Backspace to the operation (MacBooks have no dedicated Delete key). */
  public void bindDelete(Runnable operation) {
    for (KeyStroke deleteKey : deleteKeyStrokes()) {
      bind(deleteKey, operation);
    }
  }

  /** Binds the key with the platform shortcut modifier (Cmd on macOS, Ctrl elsewhere). */
  public void bindMenuShortcut(int keyCode, Runnable operation) {
    bind(keyCode, menuShortcutMask(), operation);
  }

  /** Binds the key with the platform shortcut modifier combined with extra modifiers. */
  public void bindMenuShortcut(int keyCode, int extraModifiers, Runnable operation) {
    bind(keyCode, menuShortcutMask() | extraModifiers, operation);
  }

  /** Runs the operation on the key and shows the diagram as it is afterwards. */
  public void bind(int keyCode, int modifiers, Runnable operation) {
    bind(KeyStroke.getKeyStroke(keyCode, modifiers), operation);
  }

  /** Runs the operation on the key and shows the diagram as it is afterwards. */
  public void bind(KeyStroke keyStroke, Runnable operation) {
    keyHolder.registerKeyboardAction(e -> {
      if (!isTextTyped.getAsBoolean()) {
        operation.run();
        showDiagram.run();
      }
    }, keyStroke, condition);
  }

  /** Binds the arrow keys to moving the selection, by {@link #NUDGE_STEP} with the key alone and by
   * {@link #BIG_NUDGE_STEP} with Shift. A key which the selection can't use is left to the scroll pane around the canvas.
   * It is bound to the canvas, because there the scroll pane's own arrow keys would win over the window's.
   * @param canNudge tells whether the selection can be moved by the distance (dx, dy)
   * @param nudge moves the selection by the distance */
  public void bindNudging(JComponent canvas, BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge) {
    bindNudging(canvas, canNudge, nudge, () -> NUDGE_STEP, () -> BIG_NUDGE_STEP);
  }

  /** As {@link #bindNudging(JComponent, BiPredicate, BiConsumer)}, but the steps are asked at every key press.
   * @param plainStep the step of the key alone
   * @param shiftStep the step of the key with Shift */
  public void bindNudging(JComponent canvas, BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge,
                          IntSupplier plainStep, IntSupplier shiftStep) {
    bindNudgeKey(canvas, KeyEvent.VK_LEFT, -1, 0, canNudge, nudge, plainStep, shiftStep);
    bindNudgeKey(canvas, KeyEvent.VK_RIGHT, 1, 0, canNudge, nudge, plainStep, shiftStep);
    bindNudgeKey(canvas, KeyEvent.VK_UP, 0, -1, canNudge, nudge, plainStep, shiftStep);
    bindNudgeKey(canvas, KeyEvent.VK_DOWN, 0, 1, canNudge, nudge, plainStep, shiftStep);
  }

  private void bindNudgeKey(JComponent canvas, int keyCode, int directionX, int directionY,
                            BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge,
                            IntSupplier plainStep, IntSupplier shiftStep) {
    bindNudgeKey(canvas, keyCode, 0, plainStep, directionX, directionY, canNudge, nudge);
    bindNudgeKey(canvas, keyCode, InputEvent.SHIFT_DOWN_MASK, shiftStep, directionX, directionY, canNudge, nudge);
  }

  private void bindNudgeKey(JComponent canvas, int keyCode, int modifiers, IntSupplier step, int directionX,
                            int directionY, BiPredicate<Integer, Integer> canNudge, BiConsumer<Integer, Integer> nudge) {
    String name = "nudge " + keyCode + " " + modifiers;
    canvas.getInputMap(JComponent.WHEN_FOCUSED).put(KeyStroke.getKeyStroke(keyCode, modifiers), name);
    canvas.getActionMap().put(name, new NudgeAction(directionX, directionY, step, canNudge, nudge, showDiagram));
  }
}
