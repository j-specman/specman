package classman.common.editor;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.Locale;

/**
 * Platform-aware mouse gestures and keyboard shortcuts for the diagram editors.
 * <p>
 * On macOS, Ctrl+left-click is the standard equivalent of right-click and popup menus open on
 * {@code mousePressed}; on Windows and Linux right-click opens them on {@code mouseReleased}.
 * Primary keyboard shortcuts, wheel zoom, and additive multi-selection use Cmd ({@code META_DOWN_MASK})
 * on macOS and Ctrl ({@code CTRL_DOWN_MASK}) elsewhere.
 */
public final class PlatformInput {
  private PlatformInput() {}

  public static boolean isMac() {
    return System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
  }

  /** Whether the mouse event should open a context menu right now. Must be checked in both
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
   * Ctrl+left button on macOS), regardless of event phase. */
  public static boolean isContextMenuGesture(MouseEvent e) {
    return e.isPopupTrigger()
      || SwingUtilities.isRightMouseButton(e)
      || (isMac() && SwingUtilities.isLeftMouseButton(e) && e.isControlDown());
  }

  /** Whether the event is a primary (left) button interaction that is not a context-menu gesture
   * (excludes Ctrl+left-click on macOS). */
  public static boolean isPrimaryButton(MouseEvent e) {
    return SwingUtilities.isLeftMouseButton(e) && !isContextMenuGesture(e);
  }

  /** The primary menu/selection shortcut modifier mask: Cmd on macOS, Ctrl elsewhere. */
  public static int menuShortcutMask() {
    return isMac() ? InputEvent.META_DOWN_MASK : InputEvent.CTRL_DOWN_MASK;
  }

  /** A {@link KeyStroke} using the platform shortcut modifier (Cmd on macOS, Ctrl elsewhere). */
  public static KeyStroke menuShortcut(int keyCode) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask());
  }

  /** A {@link KeyStroke} combining the platform shortcut modifier with extra modifiers. */
  public static KeyStroke menuShortcut(int keyCode, int extraModifiers) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask() | extraModifiers);
  }

  /** Whether the platform's primary shortcut modifier is held: Cmd on macOS, Ctrl elsewhere. */
  public static boolean isMenuShortcutDown(InputEvent e) {
    return isMac() ? e.isMetaDown() : e.isControlDown();
  }
}
