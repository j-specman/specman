package common;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Predicate;

/**
 * Default implementation of {@link SystemUiInputConventions} for Windows, Linux, and other non-macOS
 * platforms.
 * <p>
 * Popup menus open on right-click {@code mouseReleased}, and primary keyboard shortcuts, wheel
 * zoom, multi-selection, and link/step-jump clicks use Ctrl ({@code CTRL_DOWN_MASK}).
 */
final class DefaultUiInputConventions implements SystemUiInputConventions {

  @Override
  public boolean isPopupTrigger(MouseEvent e) {
    return e.isPopupTrigger()
      || (e.getID() == MouseEvent.MOUSE_RELEASED && SwingUtilities.isRightMouseButton(e));
  }

  @Override
  public boolean isContextMenuGesture(MouseEvent e) {
    return e.isPopupTrigger() || SwingUtilities.isRightMouseButton(e);
  }

  @Override
  public int menuShortcutMask() {
    return InputEvent.CTRL_DOWN_MASK;
  }

  @Override
  public int menuShortcutKeyCode() {
    return KeyEvent.VK_CONTROL;
  }

  @Override
  public boolean isMenuShortcutDown(InputEvent e) {
    return e.isControlDown();
  }

  @Override
  public boolean isPrintableKeyTyped(KeyEvent e) {
    char ch = e.getKeyChar();
    return ch != KeyEvent.CHAR_UNDEFINED && ch >= 0x20 && ch != 0x7F
      && !e.isMetaDown() && e.isControlDown() == e.isAltDown();
  }

  @Override
  public KeyStroke redoKeyStroke() {
    return menuShortcut(KeyEvent.VK_Y);
  }

  @Override
  public List<KeyStroke> refreshKeyStrokes() {
    return List.of(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0));
  }

  @Override
  public boolean isRefreshKey(KeyEvent e) {
    return e.getKeyCode() == KeyEvent.VK_F5;
  }

  @Override
  public KeyStroke exitKeyStroke() {
    return menuShortcut(KeyEvent.VK_Q, InputEvent.SHIFT_DOWN_MASK);
  }

  @Override
  public KeyStroke settingsKeyStroke() {
    return null;
  }

  @Override
  public KeyStroke adaptForPlatform(KeyStroke keyStroke) {
    return keyStroke;
  }

  @Override
  public String platformKey(String baseKey, Predicate<String> hasKey) {
    return baseKey;
  }
}
