package common;

import javax.swing.KeyStroke;
import javax.swing.SwingUtilities;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.function.Predicate;

/**
 * Platform-aware mouse gestures, keyboard shortcuts, and resource key resolution shared across
 * Specman and Classman.
 * <p>
 * All platform-specific input rules are encapsulated behind this interface with dedicated
 * implementations ({@link MacUiInputConventions} for macOS and {@link DefaultUiInputConventions}
 * for Windows and Linux). Callers should obtain the active instance via {@link #current()} and use
 * the semantic methods below instead of branching on the operating system.
 * <p>
 * The active implementation is detected once from the {@code os.name} system property. Tests that
 * modify {@code os.name} must call {@link #reinitialize()} afterwards (and again when restoring the
 * property) so the cached instance is refreshed.
 */
public interface UiInputConventions {

  /** Returns the active conventions instance for the current operating system. */
  static UiInputConventions current() {
    return UiInputConventionsHolder.current();
  }

  /** Re-detects the active conventions instance from the current {@code os.name} system property. */
  static void reinitialize() {
    UiInputConventionsHolder.reinitialize();
  }

  /** Whether the given mouse event should open a context menu right now. Must be checked in both
   * {@code mousePressed} and {@code mouseReleased}. */
  boolean isPopupTrigger(MouseEvent e);

  /** Whether the event uses a context-menu button/modifier combination (right button anywhere, or
   * Ctrl+left button on macOS), regardless of event phase (pressed/released/clicked). */
  boolean isContextMenuGesture(MouseEvent e);

  /** Whether the event is a primary (left) button interaction that is not a context-menu gesture
   * (e.g. excludes Ctrl+left-click on macOS). */
  default boolean isPrimaryButton(MouseEvent e) {
    return SwingUtilities.isLeftMouseButton(e) && !isContextMenuGesture(e);
  }

  /** The primary menu/selection shortcut modifier mask: Cmd on macOS, Ctrl elsewhere. */
  int menuShortcutMask();

  /** Key code of the primary shortcut modifier ({@link KeyEvent#VK_META} on macOS,
   * {@link KeyEvent#VK_CONTROL} elsewhere), for checking modifier state via key-code tracking. */
  int menuShortcutKeyCode();

  /** A {@link KeyStroke} using the platform shortcut modifier (Cmd on macOS, Ctrl elsewhere). */
  default KeyStroke menuShortcut(int keyCode) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask());
  }

  /** A {@link KeyStroke} combining the platform shortcut modifier with extra modifiers (e.g.
   * {@link InputEvent#SHIFT_DOWN_MASK}). */
  default KeyStroke menuShortcut(int keyCode, int extraModifiers) {
    return KeyStroke.getKeyStroke(keyCode, menuShortcutMask() | extraModifiers);
  }

  /** Whether the platform's primary shortcut modifier is held: Cmd on macOS, Ctrl elsewhere. */
  boolean isMenuShortcutDown(InputEvent e);

  /** Whether the event is a plain menu-shortcut press for the given key (Cmd+key on macOS,
   * Ctrl+key elsewhere, without Shift or Alt). */
  default boolean isShortcut(KeyEvent e, int keyCode) {
    return isMenuShortcutDown(e) && !e.isAltDown() && !e.isShiftDown() && e.getKeyCode() == keyCode;
  }

  /** Whether the event presses either Delete or Backspace (important on MacBooks without a
   * dedicated Delete key). */
  default boolean isDeleteKey(KeyEvent e) {
    return e.getKeyCode() == KeyEvent.VK_DELETE || e.getKeyCode() == KeyEvent.VK_BACK_SPACE;
  }

  /** Primary redo shortcut (for menu accelerators): Cmd+Shift+Z on macOS, Ctrl+Y elsewhere. */
  KeyStroke redoKeyStroke();

  /** All accepted redo shortcuts for keyboard bindings: Cmd+Shift+Z on macOS, Ctrl+Y and
   * Ctrl+Shift+Z elsewhere. */
  default List<KeyStroke> redoKeyStrokes() {
    KeyStroke primary = redoKeyStroke();
    KeyStroke shiftZ = menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK);
    return primary.equals(shiftZ) ? List.of(primary) : List.of(primary, shiftZ);
  }

  /** Refresh shortcuts for keyboard bindings: F5 on all platforms, and additionally Cmd+R on macOS. */
  List<KeyStroke> refreshKeyStrokes();

  /** Whether the event triggers a refresh: F5 on all platforms, and additionally Cmd+R on macOS. */
  boolean isRefreshKey(KeyEvent e);

  /** Exit shortcut: Cmd+Q on macOS, Ctrl+Shift+Q elsewhere. */
  KeyStroke exitKeyStroke();

  /** Settings shortcut: Cmd+, on macOS, none elsewhere. */
  KeyStroke settingsKeyStroke();

  /**
   * Adapts a Windows/Linux-oriented {@link KeyStroke} (such as those hardcoded in the SHEF library)
   * for the current platform.
   */
  KeyStroke adaptForPlatform(KeyStroke keyStroke);

  /**
   * Resolves a platform-specific i18n resource key (e.g. {@code baseKey + ".mac"} on macOS when
   * {@code hasKey} reports it as available; otherwise {@code baseKey}).
   */
  String platformKey(String baseKey, Predicate<String> hasKey);
}
