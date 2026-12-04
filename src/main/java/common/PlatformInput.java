package common;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.MouseEvent;
import java.util.Locale;

/**
 * Platform-aware mouse gestures and keyboard shortcut primitives shared across Specman and Classman.
 * <p>
 * On macOS, Ctrl+left-click is the standard equivalent of right-click (for one-button mice and
 * trackpads) and popup menus open on {@code mousePressed}; on Windows and Linux right-click opens
 * them on {@code mouseReleased}. Primary keyboard shortcuts, wheel zoom, multi-selection, and
 * link/step-jump clicks use Cmd ({@code META_DOWN_MASK}) on macOS and Ctrl ({@code CTRL_DOWN_MASK})
 * elsewhere.
 * <p>
 * {@link #isMac()} reads {@code os.name} on each call so tests can exercise both platforms by
 * setting the system property.
 */
public final class PlatformInput {
  private PlatformInput() {}

  public static boolean isMac() {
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
}
