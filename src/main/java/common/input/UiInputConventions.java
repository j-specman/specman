package common.input;

import javax.swing.KeyStroke;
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
 * All platform-specific input rules are encapsulated in {@link SystemUiInputConventions}
 * implementations ({@link MacUiInputConventions} for macOS and {@link DefaultUiInputConventions}
 * for Windows and Linux). This class wraps the active singleton behind static methods designed for
 * static imports so callers stay concise without branching on the operating system.
 * <p>
 * The active implementation is detected once from the {@code os.name} system property. Tests that
 * modify {@code os.name} must call {@link #reinitialize()} afterwards (and again when restoring the
 * property) so the cached instance is refreshed.
 */
public final class UiInputConventions {
  private static final SystemUiInputConventions MAC = new MacUiInputConventions();
  private static final SystemUiInputConventions DEFAULT = new DefaultUiInputConventions();

  private static volatile SystemUiInputConventions current = detect();

  private UiInputConventions() {}

  /** Re-detects the active conventions instance from the current {@code os.name} system property. */
  public static void reinitialize() {
    current = detect();
  }

  static SystemUiInputConventions current() {
    return current;
  }

  private static SystemUiInputConventions detect() {
    boolean mac = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    return mac ? MAC : DEFAULT;
  }

  /** Whether the given mouse event should open a context menu right now. Must be checked in both
   * {@code mousePressed} and {@code mouseReleased}. */
  public static boolean isPopupTrigger(MouseEvent e) {
    return current.isPopupTrigger(e);
  }

  /** Whether the event uses a context-menu button/modifier combination (right button anywhere, or
   * Ctrl+left button on macOS), regardless of event phase (pressed/released/clicked). */
  public static boolean isContextMenuGesture(MouseEvent e) {
    return current.isContextMenuGesture(e);
  }

  /** Whether the event is a primary (left) button interaction that is not a context-menu gesture
   * (e.g. excludes Ctrl+left-click on macOS). */
  public static boolean isPrimaryButton(MouseEvent e) {
    return current.isPrimaryButton(e);
  }

  /** The primary menu/selection shortcut modifier mask: Cmd on macOS, Ctrl elsewhere. */
  public static int menuShortcutMask() {
    return current.menuShortcutMask();
  }

  /** Key code of the primary shortcut modifier ({@link KeyEvent#VK_META} on macOS,
   * {@link KeyEvent#VK_CONTROL} elsewhere), for checking modifier state via key-code tracking. */
  public static int menuShortcutKeyCode() {
    return current.menuShortcutKeyCode();
  }

  /** A {@link KeyStroke} using the platform shortcut modifier (Cmd on macOS, Ctrl elsewhere). */
  public static KeyStroke menuShortcut(int keyCode) {
    return current.menuShortcut(keyCode);
  }

  /** A {@link KeyStroke} combining the platform shortcut modifier with extra modifiers (e.g.
   * {@link InputEvent#SHIFT_DOWN_MASK}). */
  public static KeyStroke menuShortcut(int keyCode, int extraModifiers) {
    return current.menuShortcut(keyCode, extraModifiers);
  }

  /** Whether the platform's primary shortcut modifier is held: Cmd on macOS, Ctrl elsewhere. */
  public static boolean isMenuShortcutDown(InputEvent e) {
    return current.isMenuShortcutDown(e);
  }

  /** Whether the key is held which switches the grid off while an element is placed or dragged, as in PowerPoint: Cmd on
   * macOS, where Option is for dragging a copy, Alt elsewhere. */
  public static boolean isGridSuspendedDown(InputEvent e) {
    return current.isGridSuspendedDown(e);
  }

  /** Whether the key is held which makes a size handle scale around the center, as in PowerPoint: Option on macOS, where
   * Cmd is the menu shortcut, Ctrl elsewhere. */
  public static boolean isScalingFromCenterDown(InputEvent e) {
    return current.isScalingFromCenterDown(e);
  }

  /** Whether the event is a plain menu-shortcut press for the given key (Cmd+key on macOS,
   * Ctrl+key elsewhere, without Shift or Alt). */
  public static boolean isShortcut(KeyEvent e, int keyCode) {
    return current.isShortcut(e, keyCode);
  }

  /** Whether the event presses either Delete or Backspace (important on MacBooks without a
   * dedicated Delete key). */
  public static boolean isDeleteKey(KeyEvent e) {
    return current.isDeleteKey(e);
  }

  /** All accepted delete shortcuts for keyboard bindings: Delete and Backspace (MacBooks have no
   * dedicated Delete key). */
  public static List<KeyStroke> deleteKeyStrokes() {
    return current.deleteKeyStrokes();
  }

  /** Primary redo shortcut (for menu accelerators): Cmd+Shift+Z on macOS, Ctrl+Y elsewhere. */
  public static KeyStroke redoKeyStroke() {
    return current.redoKeyStroke();
  }

  /** All accepted redo shortcuts for keyboard bindings: Cmd+Shift+Z on macOS, Ctrl+Y and
   * Ctrl+Shift+Z elsewhere. */
  public static List<KeyStroke> redoKeyStrokes() {
    return current.redoKeyStrokes();
  }

  /** Refresh shortcuts for keyboard bindings: F5 on all platforms, and additionally Cmd+R on macOS. */
  public static List<KeyStroke> refreshKeyStrokes() {
    return current.refreshKeyStrokes();
  }

  /** Whether the event triggers a refresh: F5 on all platforms, and additionally Cmd+R on macOS. */
  public static boolean isRefreshKey(KeyEvent e) {
    return current.isRefreshKey(e);
  }

  /** Exit shortcut: Cmd+Q on macOS, Ctrl+Shift+Q elsewhere. */
  public static KeyStroke exitKeyStroke() {
    return current.exitKeyStroke();
  }

  /** Settings shortcut: Cmd+, on macOS, none elsewhere. */
  public static KeyStroke settingsKeyStroke() {
    return current.settingsKeyStroke();
  }

  /**
   * Adapts a Windows/Linux-oriented {@link KeyStroke} (such as those hardcoded in the SHEF library)
   * for the current platform.
   */
  public static KeyStroke adaptForPlatform(KeyStroke keyStroke) {
    return current.adaptForPlatform(keyStroke);
  }

  /**
   * Resolves a platform-specific i18n resource key (e.g. {@code baseKey + ".mac"} on macOS when
   * {@code hasKey} reports it as available; otherwise {@code baseKey}).
   */
  public static String platformKey(String baseKey, Predicate<String> hasKey) {
    return current.platformKey(baseKey, hasKey);
  }
}
