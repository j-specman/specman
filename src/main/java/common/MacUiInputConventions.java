package common;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Predicate;

/**
 * macOS implementation of {@link SystemUiInputConventions}.
 * <p>
 * Ctrl+left-click is treated as a context-menu gesture (for one-button mice and trackpads) and
 * popup menus open on {@code mousePressed}. Primary keyboard shortcuts, wheel zoom,
 * multi-selection, and link/step-jump clicks use Cmd ({@code META_DOWN_MASK}).
 */
final class MacUiInputConventions implements SystemUiInputConventions {

  @Override
  public boolean isPopupTrigger(MouseEvent e) {
    return e.isPopupTrigger()
      || (e.getID() == MouseEvent.MOUSE_PRESSED && isContextMenuGesture(e));
  }

  @Override
  public boolean isContextMenuGesture(MouseEvent e) {
    return e.isPopupTrigger()
      || SwingUtilities.isRightMouseButton(e)
      || (SwingUtilities.isLeftMouseButton(e) && e.isControlDown());
  }

  @Override
  public int menuShortcutMask() {
    return InputEvent.META_DOWN_MASK;
  }

  @Override
  public int menuShortcutKeyCode() {
    return KeyEvent.VK_META;
  }

  @Override
  public boolean isMenuShortcutDown(InputEvent e) {
    return e.isMetaDown();
  }

  @Override
  public boolean isPrintableKeyTyped(KeyEvent e) {
    char ch = e.getKeyChar();
    return ch != KeyEvent.CHAR_UNDEFINED && ch >= 0x20 && ch != 0x7F
      && !e.isControlDown() && !e.isMetaDown();
  }

  @Override
  public KeyStroke redoKeyStroke() {
    return menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK);
  }

  @Override
  public List<KeyStroke> refreshKeyStrokes() {
    return List.of(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0), menuShortcut(KeyEvent.VK_R));
  }

  @Override
  public boolean isRefreshKey(KeyEvent e) {
    return e.getKeyCode() == KeyEvent.VK_F5 || isShortcut(e, KeyEvent.VK_R);
  }

  @Override
  public KeyStroke exitKeyStroke() {
    return menuShortcut(KeyEvent.VK_Q);
  }

  @Override
  public KeyStroke settingsKeyStroke() {
    return menuShortcut(KeyEvent.VK_COMMA);
  }

  /**
   * Adapts a Windows/Linux-oriented {@link KeyStroke} (such as those hardcoded in the SHEF library)
   * for macOS:
   * <ul>
   *   <li>Ctrl-based shortcuts are mapped to Cmd (preserving Shift/Alt).</li>
   *   <li>Bare Option/Alt shortcuts (e.g. SHEF's paragraph styles {@code Alt+1..6}) would intercept
   *       special characters on macOS keyboards (such as {@code [} and {@code ]} on German layouts),
   *       so they are moved to {@code Cmd+Option+...}. {@code Alt+D} (Body Text) becomes
   *       {@code Cmd+Option+0} to avoid toggling the macOS Dock ({@code Cmd+Option+D}), and
   *       {@code Alt+Q} (Blockquote) has its accelerator removed to avoid macOS's system
   *       {@code Cmd+Option+Q} shortcut.</li>
   * </ul>
   */
  @Override
  public KeyStroke adaptForPlatform(KeyStroke keyStroke) {
    if (keyStroke == null) {
      return null;
    }
    int modifiers = keyStroke.getModifiers();
    boolean hasCtrl = (modifiers & (InputEvent.CTRL_DOWN_MASK | InputEvent.CTRL_MASK)) != 0;
    boolean hasAlt = (modifiers & (InputEvent.ALT_DOWN_MASK | InputEvent.ALT_MASK)) != 0;
    boolean hasMeta = (modifiers & (InputEvent.META_DOWN_MASK | InputEvent.META_MASK)) != 0;
    boolean hasShift = (modifiers & (InputEvent.SHIFT_DOWN_MASK | InputEvent.SHIFT_MASK)) != 0;

    if (hasCtrl) {
      int adapted = InputEvent.META_DOWN_MASK
        | (hasShift ? InputEvent.SHIFT_DOWN_MASK : 0)
        | (hasAlt ? InputEvent.ALT_DOWN_MASK : 0);
      return KeyStroke.getKeyStroke(keyStroke.getKeyCode(), adapted, keyStroke.isOnKeyRelease());
    }
    if (hasAlt && !hasMeta) {
      int keyCode = keyStroke.getKeyCode();
      if (keyCode == KeyEvent.VK_Q) {
        return null;
      }
      int adaptedKeyCode = keyCode == KeyEvent.VK_D ? KeyEvent.VK_0 : keyCode;
      int adapted = InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK
        | (hasShift ? InputEvent.SHIFT_DOWN_MASK : 0);
      return KeyStroke.getKeyStroke(adaptedKeyCode, adapted, keyStroke.isOnKeyRelease());
    }
    return keyStroke;
  }

  @Override
  public String platformKey(String baseKey, Predicate<String> hasKey) {
    String macKey = baseKey + ".mac";
    return hasKey.test(macKey) ? macKey : baseKey;
  }
}
