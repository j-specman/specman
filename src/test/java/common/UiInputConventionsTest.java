package common;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

class UiInputConventionsTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final String originalOsName = System.getProperty("os.name");
  private final Component target = new JLabel();

  @AfterEach
  void restoreOsName() {
    if (originalOsName == null) {
      System.clearProperty("os.name");
    } else {
      System.setProperty("os.name", originalOsName);
    }
    UiInputConventions.reinitialize();
  }

  @Test
  void reinitializeSelectsPlatformImplementationAndCachesUntilNextReinitialize() {
    UiInputConventions mac = forOs("Mac OS X");
    assertEquals(MacUiInputConventions.class, mac.getClass());

    // Changing os.name alone keeps the cached instance until reinitialize() is called
    System.setProperty("os.name", "Windows 11");
    assertSame(mac, UiInputConventions.current());

    UiInputConventions.reinitialize();
    UiInputConventions windows = UiInputConventions.current();
    assertEquals(DefaultUiInputConventions.class, windows.getClass());

    UiInputConventions linux = forOs("Linux");
    assertEquals(DefaultUiInputConventions.class, linux.getClass());
    assertSame(windows, linux);
  }

  @Test
  void macCtrlLeftClickIsPopupTriggerOnPressAndNotPrimary() {
    UiInputConventions mac = forOs("Mac OS X");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, true);
    MouseEvent pressedWithoutFlag = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent clicked = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertTrue(mac.isPopupTrigger(pressed));
    assertTrue(mac.isPopupTrigger(pressedWithoutFlag));
    assertFalse(mac.isPopupTrigger(released));
    assertFalse(mac.isPopupTrigger(clicked));

    assertFalse(mac.isPrimaryButton(pressed));
    assertFalse(mac.isPrimaryButton(released));
    assertFalse(mac.isPrimaryButton(clicked));
  }

  @Test
  void macRightClickIsPopupTriggerOnPressOnly() {
    UiInputConventions mac = forOs("Mac OS X");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, true);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, false);

    assertTrue(mac.isPopupTrigger(pressed));
    assertFalse(mac.isPopupTrigger(released));
    assertFalse(mac.isPrimaryButton(pressed));
  }

  @Test
  void windowsRightClickIsPopupTriggerOnReleaseOnly() {
    UiInputConventions win = forOs("Windows 11");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, true);
    MouseEvent releasedWithoutFlag = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, false);

    assertFalse(win.isPopupTrigger(pressed));
    assertTrue(win.isPopupTrigger(released));
    assertTrue(win.isPopupTrigger(releasedWithoutFlag));
    assertFalse(win.isPrimaryButton(pressed));
  }

  @Test
  void windowsCtrlLeftClickIsNotPopupTriggerAndStaysPrimary() {
    UiInputConventions win = forOs("Windows 11");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent clicked = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertFalse(win.isPopupTrigger(pressed));
    assertFalse(win.isPopupTrigger(released));
    assertFalse(win.isPopupTrigger(clicked));
    assertTrue(win.isPrimaryButton(pressed));
    assertTrue(win.isPrimaryButton(clicked));
  }

  @Test
  void menuShortcutsUseCmdOnMacAndCtrlElsewhere() {
    MouseEvent withMeta = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.META_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent withCtrl = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    UiInputConventions mac = forOs("Mac OS X");
    assertEquals(InputEvent.META_DOWN_MASK, mac.menuShortcutMask());
    assertEquals(KeyEvent.VK_META, mac.menuShortcutKeyCode());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), mac.menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      mac.menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      mac.redoKeyStroke());
    assertEquals(
      List.of(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
      mac.redoKeyStrokes());
    assertEquals(
      List.of(
        KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
        KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.META_DOWN_MASK)),
      mac.refreshKeyStrokes());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.META_DOWN_MASK), mac.exitKeyStroke());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK), mac.settingsKeyStroke());
    assertTrue(mac.isMenuShortcutDown(withMeta));
    assertFalse(mac.isMenuShortcutDown(withCtrl));
    assertTrue(mac.isPrimaryButton(withMeta));

    UiInputConventions win = forOs("Windows 11");
    assertEquals(InputEvent.CTRL_DOWN_MASK, win.menuShortcutMask());
    assertEquals(KeyEvent.VK_CONTROL, win.menuShortcutKeyCode());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), win.menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      win.menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), win.redoKeyStroke());
    assertEquals(
      List.of(
        KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK),
        KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
      win.redoKeyStrokes());
    assertEquals(List.of(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0)), win.refreshKeyStrokes());
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      win.exitKeyStroke());
    assertNull(win.settingsKeyStroke());
    assertTrue(win.isMenuShortcutDown(withCtrl));
    assertFalse(win.isMenuShortcutDown(withMeta));
  }

  @Test
  void keyEventShortcutAndRefreshChecks() {
    KeyEvent cmdC = keyEvent(KeyEvent.VK_C, InputEvent.META_DOWN_MASK);
    KeyEvent ctrlC = keyEvent(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK);
    KeyEvent cmdShiftC = keyEvent(KeyEvent.VK_C, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    KeyEvent cmdR = keyEvent(KeyEvent.VK_R, InputEvent.META_DOWN_MASK);
    KeyEvent ctrlR = keyEvent(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK);
    KeyEvent f5 = keyEvent(KeyEvent.VK_F5, 0);

    UiInputConventions mac = forOs("Mac OS X");
    assertTrue(mac.isShortcut(cmdC, KeyEvent.VK_C));
    assertFalse(mac.isShortcut(ctrlC, KeyEvent.VK_C));
    assertFalse(mac.isShortcut(cmdShiftC, KeyEvent.VK_C));
    assertTrue(mac.isRefreshKey(f5));
    assertTrue(mac.isRefreshKey(cmdR));
    assertFalse(mac.isRefreshKey(ctrlR));

    UiInputConventions win = forOs("Windows 11");
    assertTrue(win.isShortcut(ctrlC, KeyEvent.VK_C));
    assertFalse(win.isShortcut(cmdC, KeyEvent.VK_C));
    assertTrue(win.isRefreshKey(f5));
    assertFalse(win.isRefreshKey(cmdR));
    assertFalse(win.isRefreshKey(ctrlR));
  }

  @Test
  void deleteKeyAcceptsDeleteAndBackspace() {
    UiInputConventions current = UiInputConventions.current();
    assertTrue(current.isDeleteKey(keyEvent(KeyEvent.VK_DELETE, 0)));
    assertTrue(current.isDeleteKey(keyEvent(KeyEvent.VK_BACK_SPACE, 0)));
    assertFalse(current.isDeleteKey(keyEvent(KeyEvent.VK_X, 0)));
  }

  @Test
  void adaptForPlatformOnMacAndWindows() {
    KeyStroke ctrlB = KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_MASK);
    KeyStroke shiftCtrlY = KeyStroke.getKeyStroke("shift ctrl Y");
    KeyStroke alt5 = KeyStroke.getKeyStroke(KeyEvent.VK_5, InputEvent.ALT_MASK);
    KeyStroke altD = KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.ALT_MASK);
    KeyStroke altQ = KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.ALT_MASK);
    KeyStroke shiftEnter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_MASK);

    UiInputConventions mac = forOs("Mac OS X");
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.META_DOWN_MASK), mac.adaptForPlatform(ctrlB));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      mac.adaptForPlatform(shiftCtrlY));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_5, InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
      mac.adaptForPlatform(alt5));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
      mac.adaptForPlatform(altD));
    assertNull(mac.adaptForPlatform(altQ));
    assertEquals(shiftEnter, mac.adaptForPlatform(shiftEnter));

    UiInputConventions win = forOs("Windows 11");
    assertEquals(ctrlB, win.adaptForPlatform(ctrlB));
    assertEquals(shiftCtrlY, win.adaptForPlatform(shiftCtrlY));
    assertEquals(alt5, win.adaptForPlatform(alt5));
    assertEquals(altD, win.adaptForPlatform(altD));
    assertEquals(altQ, win.adaptForPlatform(altQ));
  }

  @Test
  void platformKeyUsesMacVariantWhenPresentOnMacOnly() {
    Set<String> available = Set.of("msg.hint", "msg.hint.mac", "msg.plain");

    UiInputConventions mac = forOs("Mac OS X");
    assertEquals("msg.hint.mac", mac.platformKey("msg.hint", available::contains));
    assertEquals("msg.plain", mac.platformKey("msg.plain", available::contains));

    UiInputConventions win = forOs("Windows 11");
    assertEquals("msg.hint", win.platformKey("msg.hint", available::contains));
    assertEquals("msg.plain", win.platformKey("msg.plain", available::contains));
  }

  private static UiInputConventions forOs(String osName) {
    System.setProperty("os.name", osName);
    UiInputConventions.reinitialize();
    return UiInputConventions.current();
  }

  private MouseEvent mouse(int id, int modifiersEx, int button, boolean popupTrigger) {
    return new MouseEvent(target, id, 0L, modifiersEx, 1, 1, 1, popupTrigger, button);
  }

  private KeyEvent keyEvent(int keyCode, int modifiersEx) {
    return new KeyEvent(target, KeyEvent.KEY_PRESSED, 0L, modifiersEx, keyCode, KeyEvent.CHAR_UNDEFINED);
  }
}
