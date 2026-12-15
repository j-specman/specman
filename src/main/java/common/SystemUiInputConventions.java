package common;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Predicate;

/**
 * Platform-specific strategy behind {@link UiInputConventions}, implemented by
 * {@link MacUiInputConventions} for macOS and {@link DefaultUiInputConventions} for Windows and
 * Linux.
 */
interface SystemUiInputConventions {

  boolean isPopupTrigger(MouseEvent e);

  boolean isContextMenuGesture(MouseEvent e);

  default boolean isPrimaryButton(MouseEvent e) {
    return SwingUtilities.isLeftMouseButton(e) && !isContextMenuGesture(e);
  }

  int menuShortcutMask();

  int menuShortcutKeyCode();

  default KeyStroke menuShortcut(int keyCode) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask());
  }

  default KeyStroke menuShortcut(int keyCode, int extraModifiers) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask() | extraModifiers);
  }

  boolean isMenuShortcutDown(InputEvent e);

  default boolean isShortcut(KeyEvent e, int keyCode) {
    return isMenuShortcutDown(e) && !e.isAltDown() && !e.isShiftDown() && e.getKeyCode() == keyCode;
  }

  /** Whether the given {@code KEY_TYPED} event represents a printable character rather than a
   * control key or shortcut. Matches Swing's {@code DefaultKeyTypedAction} platform modifier rules. */
  boolean isPrintableKeyTyped(KeyEvent e);

  default boolean isDeleteKey(KeyEvent e) {
    return e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE;
  }

  default List<KeyStroke> deleteKeyStrokes() {
    return List.of(
      KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0),
      KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0));
  }

  KeyStroke redoKeyStroke();

  default List<KeyStroke> redoKeyStrokes() {
    KeyStroke primary = redoKeyStroke();
    KeyStroke shiftZ = menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK);
    return primary.equals(shiftZ) ? List.of(primary) : List.of(primary, shiftZ);
  }

  List<KeyStroke> refreshKeyStrokes();

  boolean isRefreshKey(KeyEvent e);

  KeyStroke exitKeyStroke();

  KeyStroke settingsKeyStroke();

  KeyStroke adaptForPlatform(KeyStroke keyStroke);

  String platformKey(String baseKey, Predicate<String> hasKey);
}
