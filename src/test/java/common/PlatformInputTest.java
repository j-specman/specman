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
import static org.junit.jupiter.api.Assertions.assertTrue;

class PlatformInputTest {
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
  }

  @Test
  void macCtrlLeftClickIsPopupTriggerOnPressAndNotPrimary() {
    System.setProperty("os.name", "Mac OS X");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, true);
    MouseEvent pressedWithoutFlag = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent clicked = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertTrue(PlatformInput.isPopupTrigger(pressed));
    assertTrue(PlatformInput.isPopupTrigger(pressedWithoutFlag));
    assertFalse(PlatformInput.isPopupTrigger(released));
    assertFalse(PlatformInput.isPopupTrigger(clicked));

    assertFalse(PlatformInput.isPrimaryButton(pressed));
    assertFalse(PlatformInput.isPrimaryButton(released));
    assertFalse(PlatformInput.isPrimaryButton(clicked));
  }

  @Test
  void macRightClickIsPopupTriggerOnPressOnly() {
    System.setProperty("os.name", "Mac OS X");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, true);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, false);

    assertTrue(PlatformInput.isPopupTrigger(pressed));
    assertFalse(PlatformInput.isPopupTrigger(released));
    assertFalse(PlatformInput.isPrimaryButton(pressed));
  }

  @Test
  void windowsRightClickIsPopupTriggerOnReleaseOnly() {
    System.setProperty("os.name", "Windows 11");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, true);
    MouseEvent releasedWithoutFlag = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, false);

    assertFalse(PlatformInput.isPopupTrigger(pressed));
    assertTrue(PlatformInput.isPopupTrigger(released));
    assertTrue(PlatformInput.isPopupTrigger(releasedWithoutFlag));
    assertFalse(PlatformInput.isPrimaryButton(pressed));
  }

  @Test
  void windowsCtrlLeftClickIsNotPopupTriggerAndStaysPrimary() {
    System.setProperty("os.name", "Windows 11");

    MouseEvent pressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent released = mouse(MouseEvent.MOUSE_RELEASED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent clicked = mouse(MouseEvent.MOUSE_CLICKED, MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertFalse(PlatformInput.isPopupTrigger(pressed));
    assertFalse(PlatformInput.isPopupTrigger(released));
    assertFalse(PlatformInput.isPopupTrigger(clicked));
    assertTrue(PlatformInput.isPrimaryButton(pressed));
    assertTrue(PlatformInput.isPrimaryButton(clicked));
  }

  @Test
  void menuShortcutsUseCmdOnMacAndCtrlElsewhere() {
    MouseEvent withMeta = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.META_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent withCtrl = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    System.setProperty("os.name", "Mac OS X");
    assertEquals(InputEvent.META_DOWN_MASK, PlatformInput.menuShortcutMask());
    assertEquals(KeyEvent.VK_META, PlatformInput.menuShortcutKeyCode());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), PlatformInput.menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      PlatformInput.menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      PlatformInput.redoKeyStroke());
    assertEquals(
      List.of(KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
      PlatformInput.redoKeyStrokes());
    assertEquals(
      List.of(
        KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0),
        KeyStroke.getKeyStroke(KeyEvent.VK_R, InputEvent.META_DOWN_MASK)),
      PlatformInput.refreshKeyStrokes());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.META_DOWN_MASK), PlatformInput.exitKeyStroke());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_COMMA, InputEvent.META_DOWN_MASK), PlatformInput.settingsKeyStroke());
    assertTrue(PlatformInput.isMenuShortcutDown(withMeta));
    assertFalse(PlatformInput.isMenuShortcutDown(withCtrl));
    assertTrue(PlatformInput.isPrimaryButton(withMeta));

    System.setProperty("os.name", "Windows 11");
    assertEquals(InputEvent.CTRL_DOWN_MASK, PlatformInput.menuShortcutMask());
    assertEquals(KeyEvent.VK_CONTROL, PlatformInput.menuShortcutKeyCode());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), PlatformInput.menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      PlatformInput.menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK), PlatformInput.redoKeyStroke());
    assertEquals(
      List.of(
        KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.CTRL_DOWN_MASK),
        KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK)),
      PlatformInput.redoKeyStrokes());
    assertEquals(List.of(KeyStroke.getKeyStroke(KeyEvent.VK_F5, 0)), PlatformInput.refreshKeyStrokes());
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.CTRL_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      PlatformInput.exitKeyStroke());
    assertNull(PlatformInput.settingsKeyStroke());
    assertTrue(PlatformInput.isMenuShortcutDown(withCtrl));
    assertFalse(PlatformInput.isMenuShortcutDown(withMeta));
  }

  @Test
  void keyEventShortcutAndRefreshChecks() {
    KeyEvent cmdC = keyEvent(KeyEvent.VK_C, InputEvent.META_DOWN_MASK);
    KeyEvent ctrlC = keyEvent(KeyEvent.VK_C, InputEvent.CTRL_DOWN_MASK);
    KeyEvent cmdShiftC = keyEvent(KeyEvent.VK_C, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK);
    KeyEvent cmdR = keyEvent(KeyEvent.VK_R, InputEvent.META_DOWN_MASK);
    KeyEvent ctrlR = keyEvent(KeyEvent.VK_R, InputEvent.CTRL_DOWN_MASK);
    KeyEvent f5 = keyEvent(KeyEvent.VK_F5, 0);

    System.setProperty("os.name", "Mac OS X");
    assertTrue(PlatformInput.isShortcut(cmdC, KeyEvent.VK_C));
    assertFalse(PlatformInput.isShortcut(ctrlC, KeyEvent.VK_C));
    assertFalse(PlatformInput.isShortcut(cmdShiftC, KeyEvent.VK_C));
    assertTrue(PlatformInput.isRefreshKey(f5));
    assertTrue(PlatformInput.isRefreshKey(cmdR));
    assertFalse(PlatformInput.isRefreshKey(ctrlR));

    System.setProperty("os.name", "Windows 11");
    assertTrue(PlatformInput.isShortcut(ctrlC, KeyEvent.VK_C));
    assertFalse(PlatformInput.isShortcut(cmdC, KeyEvent.VK_C));
    assertTrue(PlatformInput.isRefreshKey(f5));
    assertFalse(PlatformInput.isRefreshKey(cmdR));
    assertFalse(PlatformInput.isRefreshKey(ctrlR));
  }

  @Test
  void deleteKeyAcceptsDeleteAndBackspace() {
    assertTrue(PlatformInput.isDeleteKey(keyEvent(KeyEvent.VK_DELETE, 0)));
    assertTrue(PlatformInput.isDeleteKey(keyEvent(KeyEvent.VK_BACK_SPACE, 0)));
    assertFalse(PlatformInput.isDeleteKey(keyEvent(KeyEvent.VK_X, 0)));
  }

  @Test
  void adaptForPlatformOnMacAndWindows() {
    KeyStroke ctrlB = KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.CTRL_MASK);
    KeyStroke shiftCtrlY = KeyStroke.getKeyStroke("shift ctrl Y");
    KeyStroke alt5 = KeyStroke.getKeyStroke(KeyEvent.VK_5, InputEvent.ALT_MASK);
    KeyStroke altD = KeyStroke.getKeyStroke(KeyEvent.VK_D, InputEvent.ALT_MASK);
    KeyStroke altQ = KeyStroke.getKeyStroke(KeyEvent.VK_Q, InputEvent.ALT_MASK);
    KeyStroke shiftEnter = KeyStroke.getKeyStroke(KeyEvent.VK_ENTER, InputEvent.SHIFT_MASK);

    System.setProperty("os.name", "Mac OS X");
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_B, InputEvent.META_DOWN_MASK), PlatformInput.adaptForPlatform(ctrlB));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Y, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      PlatformInput.adaptForPlatform(shiftCtrlY));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_5, InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
      PlatformInput.adaptForPlatform(alt5));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_0, InputEvent.META_DOWN_MASK | InputEvent.ALT_DOWN_MASK),
      PlatformInput.adaptForPlatform(altD));
    assertNull(PlatformInput.adaptForPlatform(altQ));
    assertEquals(shiftEnter, PlatformInput.adaptForPlatform(shiftEnter));

    System.setProperty("os.name", "Windows 11");
    assertEquals(ctrlB, PlatformInput.adaptForPlatform(ctrlB));
    assertEquals(shiftCtrlY, PlatformInput.adaptForPlatform(shiftCtrlY));
    assertEquals(alt5, PlatformInput.adaptForPlatform(alt5));
    assertEquals(altD, PlatformInput.adaptForPlatform(altD));
    assertEquals(altQ, PlatformInput.adaptForPlatform(altQ));
  }

  @Test
  void platformKeyUsesMacVariantWhenPresentOnMacOnly() {
    Set<String> available = Set.of("msg.hint", "msg.hint.mac", "msg.plain");

    System.setProperty("os.name", "Mac OS X");
    assertEquals("msg.hint.mac", PlatformInput.platformKey("msg.hint", available::contains));
    assertEquals("msg.plain", PlatformInput.platformKey("msg.plain", available::contains));

    System.setProperty("os.name", "Windows 11");
    assertEquals("msg.hint", PlatformInput.platformKey("msg.hint", available::contains));
    assertEquals("msg.plain", PlatformInput.platformKey("msg.plain", available::contains));
  }

  private MouseEvent mouse(int id, int modifiersEx, int button, boolean popupTrigger) {
    return new MouseEvent(target, id, 0L, modifiersEx, 1, 1, 1, popupTrigger, button);
  }

  private KeyEvent keyEvent(int keyCode, int modifiersEx) {
    return new KeyEvent(target, KeyEvent.KEY_PRESSED, 0L, modifiersEx, keyCode, KeyEvent.CHAR_UNDEFINED);
  }
}
