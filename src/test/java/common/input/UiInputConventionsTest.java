package common.input;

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

import static common.input.UiInputConventions.adaptForPlatform;
import static common.input.UiInputConventions.deleteKeyStrokes;
import static common.input.UiInputConventions.exitKeyStroke;
import static common.input.UiInputConventions.isDeleteKey;
import static common.input.UiInputConventions.isMenuShortcutDown;
import static common.input.UiInputConventions.isPopupTrigger;
import static common.input.UiInputConventions.isPrimaryButton;
import static common.input.UiInputConventions.isRefreshKey;
import static common.input.UiInputConventions.isShortcut;
import static common.input.UiInputConventions.menuShortcut;
import static common.input.UiInputConventions.menuShortcutKeyCode;
import static common.input.UiInputConventions.menuShortcutMask;
import static common.input.UiInputConventions.platformKey;
import static common.input.UiInputConventions.redoKeyStroke;
import static common.input.UiInputConventions.redoKeyStrokes;
import static common.input.UiInputConventions.refreshKeyStrokes;
import static common.input.UiInputConventions.settingsKeyStroke;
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
    switchOs("Mac OS X");
    SystemUiInputConventions mac = UiInputConventions.current();
    assertEquals(MacUiInputConventions.class, mac.getClass());

    // Changing os.name alone keeps the cached instance until reinitialize() is called
    System.setProperty("os.name", "Windows 11");
    assertSame(mac, UiInputConventions.current());

    UiInputConventions.reinitialize();
    SystemUiInputConventions windows = UiInputConventions.current();
    assertEquals(DefaultUiInputConventions.class, windows.getClass());

    switchOs("Linux");
    SystemUiInputConventions linux = UiInputConventions.current();
    assertEquals(DefaultUiInputConventions.class, linux.getClass());
    assertSame(windows, linux);
  }

  @Test
  void macCtrlLeftClickIsPopupTriggerOnPressAndNotPrimary() {
    switchOs("Mac OS X");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, true);
    MouseEvent pressedWithoutFlag = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent clicked = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertTrue(isPopupTrigger(pressed));
    assertTrue(isPopupTrigger(pressedWithoutFlag));
    assertFalse(isPopupTrigger(released));
    assertFalse(isPopupTrigger(clicked));

    assertFalse(isPrimaryButton(pressed));
    assertFalse(isPrimaryButton(released));
    assertFalse(isPrimaryButton(clicked));
  }

  @Test
  void macRightClickIsPopupTriggerOnPressOnly() {
    switchOs("Mac OS X");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, true);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, false);

    assertTrue(isPopupTrigger(pressed));
    assertFalse(isPopupTrigger(released));
    assertFalse(isPrimaryButton(pressed));
  }

  @Test
  void windowsRightClickIsPopupTriggerOnReleaseOnly() {
    switchOs("Windows 11");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, true);
    MouseEvent releasedWithoutFlag = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, false);

    assertFalse(isPopupTrigger(pressed));
    assertTrue(isPopupTrigger(released));
    assertTrue(isPopupTrigger(releasedWithoutFlag));
    assertFalse(isPrimaryButton(pressed));
  }

  @Test
  void windowsCtrlLeftClickIsNotPopupTriggerAndStaysPrimary() {
    switchOs("Windows 11");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent clicked = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertFalse(isPopupTrigger(pressed));
    assertFalse(isPopupTrigger(released));
    assertFalse(isPopupTrigger(clicked));
    assertTrue(isPrimaryButton(pressed));
    assertTrue(isPrimaryButton(clicked));
  }

  @Test
  void menuShortcutsUseCmdOnMacAndCtrlElsewhere() {
    MouseEvent withMeta = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.META_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent withCtrl = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    switchOs("Mac OS X");
    assertEquals(InputEvent.META_DOWN_MASK, menuShortcutMask());
    assertEquals(KeyEvent.VK_META, menuShortcutKeyCode());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      redoKeyStroke());
    assertEquals(
      List.of(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
      redoKeyStrokes());
    assertEquals(
      List.of(
        KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
        KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.META_DOWN_MASK)),
      refreshKeyStrokes());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.META_DOWN_MASK), exitKeyStroke());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK), settingsKeyStroke());
    assertTrue(isMenuShortcutDown(withMeta));
    assertFalse(isMenuShortcutDown(withCtrl));
    assertTrue(isPrimaryButton(withMeta));

    switchOs("Windows 11");
    assertEquals(InputEvent.CTRL_DOWN_MASK, menuShortcutMask());
    assertEquals(KeyEvent.VK_CONTROL, menuShortcutKeyCode());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), redoKeyStroke());
    assertEquals(
      List.of(
        KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK),
        KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
      redoKeyStrokes());
    assertEquals(List.of(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0)), refreshKeyStrokes());
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      exitKeyStroke());
    assertNull(settingsKeyStroke());
    assertTrue(isMenuShortcutDown(withCtrl));
    assertFalse(isMenuShortcutDown(withMeta));
  }

  @Test
  void keyEventShortcutAndRefreshChecks() {
    KeyEvent cmdC = keyEvent(KeyEvent.VK_C, InputEvent.META_DOWN_MASK);
    KeyEvent ctrlC = keyEvent(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK);
    KeyEvent cmdShiftC = keyEvent(KeyEvent.VK_C, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    KeyEvent cmdR = keyEvent(KeyEvent.VK_R, InputEvent.META_DOWN_MASK);
    KeyEvent ctrlR = keyEvent(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK);
    KeyEvent f5 = keyEvent(KeyEvent.VK_F5, 0);

    switchOs("Mac OS X");
    assertTrue(isShortcut(cmdC, KeyEvent.VK_C));
    assertFalse(isShortcut(ctrlC, KeyEvent.VK_C));
    assertFalse(isShortcut(cmdShiftC, KeyEvent.VK_C));
    assertTrue(isRefreshKey(f5));
    assertTrue(isRefreshKey(cmdR));
    assertFalse(isRefreshKey(ctrlR));

    switchOs("Windows 11");
    assertTrue(isShortcut(ctrlC, KeyEvent.VK_C));
    assertFalse(isShortcut(cmdC, KeyEvent.VK_C));
    assertTrue(isRefreshKey(f5));
    assertFalse(isRefreshKey(cmdR));
    assertFalse(isRefreshKey(ctrlR));
  }

  @Test
  void deleteKeyAcceptsDeleteAndBackspace() {
    assertTrue(isDeleteKey(keyEvent(KeyEvent.VK_DELETE, 0)));
    assertTrue(isDeleteKey(keyEvent(KeyEvent.VK_BACK_SPACE, 0)));
    assertFalse(isDeleteKey(keyEvent(KeyEvent.VK_X, 0)));
    assertEquals(
      List.of(KeyStroke.getKeyStroke(KeyEvent.VK_DELETE, 0), KeyStroke.getKeyStroke(KeyEvent.VK_BACK_SPACE, 0)),
      deleteKeyStrokes());
  }

  @Test
  void adaptForPlatformOnMacAndWindows() {
    KeyStroke ctrlB = KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_MASK);
    KeyStroke shiftCtrlY = KeyStroke.getKeyStroke("shift ctrl Y");
    KeyStroke alt5 = KeyStroke.getKeyStroke(KeyEvent.VK_5, InputEvent.ALT_MASK);
    KeyStroke altD = KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.ALT_MASK);
    KeyStroke altQ = KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.ALT_MASK);
    KeyStroke shiftEnter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_MASK);

    switchOs("Mac OS X");
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.META_DOWN_MASK), adaptForPlatform(ctrlB));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      adaptForPlatform(shiftCtrlY));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_5, InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
      adaptForPlatform(alt5));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
      adaptForPlatform(altD));
    assertNull(adaptForPlatform(altQ));
    assertEquals(shiftEnter, adaptForPlatform(shiftEnter));

    switchOs("Windows 11");
    assertEquals(ctrlB, adaptForPlatform(ctrlB));
    assertEquals(shiftCtrlY, adaptForPlatform(shiftCtrlY));
    assertEquals(alt5, adaptForPlatform(alt5));
    assertEquals(altD, adaptForPlatform(altD));
    assertEquals(altQ, adaptForPlatform(altQ));
  }

  @Test
  void platformKeyUsesMacVariantWhenPresentOnMacOnly() {
    Set<String> available = Set.of("msg.hint", "msg.hint.mac", "msg.plain");

    switchOs("Mac OS X");
    assertEquals("msg.hint.mac", platformKey("msg.hint", available::contains));
    assertEquals("msg.plain", platformKey("msg.plain", available::contains));

    switchOs("Windows 11");
    assertEquals("msg.hint", platformKey("msg.hint", available::contains));
    assertEquals("msg.plain", platformKey("msg.plain", available::contains));
  }

  private static void switchOs(String osName) {
    System.setProperty("os.name", osName);
    UiInputConventions.reinitialize();
  }

  private MouseEvent mouse(int id, int modifiersEx, int button, boolean popupTrigger) {
    return new MouseEvent(target, id, 0L, modifiersEx, 1, 1, 1, popupTrigger, button);
  }

  private KeyEvent keyEvent(int keyCode, int modifiersEx) {
    return new KeyEvent(target, KeyEvent.KEY_PRESSED, 0L, modifiersEx, keyCode, KeyEvent.CHAR_UNDEFINED);
  }
}
