package common;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;
import java.util.function.Predicate;

/**
 * Platform-aware mouse gestures, keyboard shortcuts, and resource key resolution shared across
 * Specman and Classman.
 * <p>
 * All macOS-specific platform checks are encapsulated here; callers should use the semantic
 * methods below instead of branching on the operating system.
 * <p>
 * On macOS, Ctrl+left-click is the standard equivalent of right-click (for one-button mice and
 * trackpads) and popup menus open on {@code mousePressed}; on Windows and Linux right-click opens
 * them on {@code mouseReleased}. Primary keyboard shortcuts, wheel zoom, multi-selection, and
 * link/step-jump clicks use Cmd ({@code META_DOWN_MASK}) on macOS and Ctrl ({@code CTRL_DOWN_MASK})
 * elsewhere.
 * <p>
 * The operating system property {@code os.name} is read on each call so tests can exercise both
 * platforms by setting the system property.
 */
public final class PlatformInput {
  private PlatformInput() {}

  private static boolean isMac() {
    return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
  }

  /** Whether the given mouse event should open a context menu right now. Must be checked in both
   * {@code mousePressed} and {@code mouseReleased}. */
  public static boolean isPopupTrigger(MouseEvent e) {
    if (e.isPopupTrigger()) {
      return true;
    }
    if (isMac()) {
      return e.getID() == MouseEvent.MOUSE_PRESSED && isContextMenuGesture(e);
    }
    return e.getID() == MouseEvent.MOUSE_RELEASED && SwingUtilities.isRightMouseButton(e);
  }

  /** Whether the event uses a context-menu button/modifier combination (right button anywhere, or
   * Ctrl+left button on macOS), regardless of event phase (pressed/released/clicked). */
  public static boolean isContextMenuGesture(MouseEvent e) {
    return e.isPopupTrigger()
      || SwingUtilities.isRightMouseButton(e)
      || (isMac() && SwingUtilities.isLeftMouseButton(e) && e.isControlDown());
  }

  /** Whether the event is a primary (left) button interaction that is not a context-menu gesture
   * (e.g. excludes Ctrl+left-click on macOS). */
  public static boolean isPrimaryButton(MouseEvent e) {
    return SwingUtilities.isLeftMouseButton(e) && !isContextMenuGesture(e);
  }

  /** The primary menu/selection shortcut modifier mask: Cmd on macOS, Ctrl elsewhere. */
  public static int menuShortcutMask() {
    return isMac() ? InputEvent.META_DOWN_MASK : InputEvent.CTRL_DOWN_MASK;
  }

  /** Key code of the primary shortcut modifier ({@link KeyEvent#VK_META} on macOS,
   * {@link KeyEvent#VK_CONTROL} elsewhere), for checking modifier state via key-code tracking. */
  public static int menuShortcutKeyCode() {
    return isMac() ? KeyEvent.VK_META : KeyEvent.VK_CONTROL;
  }

  /** A {@link KeyStroke} using the platform shortcut modifier (Cmd on macOS, Ctrl elsewhere). */
  public static KeyStroke menuShortcut(int keyCode) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask());
  }

  /** A {@link KeyStroke} combining the platform shortcut modifier with extra modifiers (e.g.
   * {@link InputEvent#SHIFT_DOWN_MASK}). */
  public static KeyStroke menuShortcut(int keyCode, int extraModifiers) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask() | extraModifiers);
  }

  /** Whether the platform's primary shortcut modifier is held: Cmd on macOS, Ctrl elsewhere. */
  public static boolean isMenuShortcutDown(InputEvent e) {
    return isMac() ? e.isMetaDown() : e.isControlDown();
  }

  /** Whether the key is held which switches the grid off while an element is placed or dragged, as in PowerPoint: Cmd on
   * macOS, where Option is for dragging a copy, Alt elsewhere. */
  public static boolean isGridSuspendedDown(InputEvent e) {
    return isMac() ? e.isMetaDown() : e.isAltDown();
  }

  /** Whether the key is held which makes a size handle scale around the center, as in PowerPoint: Option on macOS, where
   * Cmd is the menu shortcut, Ctrl elsewhere. */
  public static boolean isScalingFromCenterDown(InputEvent e) {
    return isMac() ? e.isAltDown() : e.isControlDown();
  }

  /** Whether the event is a plain menu-shortcut press for the given key (Cmd+key on macOS,
   * Ctrl+key elsewhere, without Shift or Alt). */
  public static boolean isShortcut(KeyEvent e, int keyCode) {
    return isMenuShortcutDown(e) && !e.isAltDown() && !e.isShiftDown() && e.getKeyCode() == keyCode;
  }

  /** Whether the event presses either Delete or Backspace (important on MacBooks without a
   * dedicated Delete key). */
  public static boolean isDeleteKey(KeyEvent e) {
    return e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE;
  }

  /** Primary redo shortcut (for menu accelerators): Cmd+Shift+Z on macOS, Ctrl+Y elsewhere. */
  public static KeyStroke redoKeyStroke() {
    return isMac()
      ? KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)
      : KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK);
  }

  /** All accepted redo shortcuts for keyboard bindings: Cmd+Shift+Z on macOS, Ctrl+Y and
   * Ctrl+Shift+Z elsewhere. */
  public static List<KeyStroke> redoKeyStrokes() {
    KeyStroke primary = redoKeyStroke();
    KeyStroke shiftZ = menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK);
    return primary.equals(shiftZ) ? List.of(primary) : List.of(primary, shiftZ);
  }

  /** Refresh shortcuts for keyboard bindings: F5 on all platforms, and additionally Cmd+R on macOS. */
  public static List<KeyStroke> refreshKeyStrokes() {
    KeyStroke f5 = KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0);
    return isMac() ? List.of(f5, menuShortcut(KeyEvent.VK_R)) : List.of(f5);
  }

  /** Whether the event triggers a refresh: F5 on all platforms, and additionally Cmd+R on macOS. */
  public static boolean isRefreshKey(KeyEvent e) {
    return e.getKeyCode() == KeyEvent.VK_F5 || (isMac() && isShortcut(e, KeyEvent.VK_R));
  }

  /** Exit shortcut: Cmd+Q on macOS, Ctrl+Shift+Q elsewhere. */
  public static KeyStroke exitKeyStroke() {
    return isMac()
      ? KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.META_DOWN_MASK)
      : KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
  }

  /** Settings shortcut: Cmd+, on macOS, none elsewhere. */
  public static KeyStroke settingsKeyStroke() {
    return isMac()
      ? KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK)
      : null;
  }

  /**
   * Adapts a Windows/Linux-oriented {@link KeyStroke} (such as those hardcoded in the SHEF library)
   * for the current platform. On non-macOS systems the key stroke is returned unchanged.
   * <p>
   * On macOS:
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
  public static KeyStroke adaptForPlatform(KeyStroke keyStroke) {
    if (keyStroke == null || !isMac()) {
      return keyStroke;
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

  /**
   * Resolves a platform-specific i18n resource key: on macOS, returns {@code baseKey + ".mac"} if
   * {@code hasKey} reports that key as available; otherwise returns {@code baseKey}.
   */
  public static String platformKey(String baseKey, Predicate<String> hasKey) {
    if (isMac()) {
      String macKey = baseKey + ".mac";
      if (hasKey.test(macKey)) {
        return macKey;
      }
    }
    return baseKey;
  }
}
