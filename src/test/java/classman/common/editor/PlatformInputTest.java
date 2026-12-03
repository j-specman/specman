package classman.common.editor;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

import javax.swing.JLabel;
import javax.swing.KeyStroke;
import java.awt.Component;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseEvent;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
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

    assertTrue(PlatformInput.isPopupTrigger(pressed));
    assertTrue(PlatformInput.isPopupTrigger(pressedWithoutFlag));
    assertFalse(PlatformInput.isPopupTrigger(released));
    assertFalse(PlatformInput.isPrimaryButton(pressed));
    assertFalse(PlatformInput.isPrimaryButton(released));
  }

  @Test
  void windowsRightClickIsPopupTriggerOnReleaseAndCtrlClickStaysPrimary() {
    System.setProperty("os.name", "Windows 11");

    MouseEvent rightPressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON3_DOWN_MASK, MouseEvent.BUTTON3, false);
    MouseEvent rightReleased = mouse(MouseEvent.MOUSE_RELEASED, 0, MouseEvent.BUTTON3, true);
    MouseEvent ctrlPressed = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    assertFalse(PlatformInput.isPopupTrigger(rightPressed));
    assertTrue(PlatformInput.isPopupTrigger(rightReleased));
    assertFalse(PlatformInput.isPrimaryButton(rightPressed));
    assertFalse(PlatformInput.isPopupTrigger(ctrlPressed));
    assertTrue(PlatformInput.isPrimaryButton(ctrlPressed));
  }

  @Test
  void shortcutModifierIsCmdOnMacAndCtrlElsewhere() {
    MouseEvent withMeta = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.META_DOWN_MASK, MouseEvent.BUTTON1, false);
    MouseEvent withCtrl = mouse(MouseEvent.MOUSE_PRESSED, MouseEvent.BUTTON1_DOWN_MASK | MouseEvent.CTRL_DOWN_MASK, MouseEvent.BUTTON1, false);

    System.setProperty("os.name", "Mac OS X");
    assertEquals(InputEvent.META_DOWN_MASK, PlatformInput.menuShortcutMask());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.META_DOWN_MASK), PlatformInput.menuShortcut(KeyEvent.VK_A));
    assertEquals(
      KeyStroke.getKeyStroke(KeyEvent.VK_Z, InputEvent.META_DOWN_MASK | InputEvent.SHIFT_DOWN_MASK),
      PlatformInput.menuShortcut(KeyEvent.VK_Z, InputEvent.SHIFT_DOWN_MASK));
    assertTrue(PlatformInput.isMenuShortcutDown(withMeta));
    assertFalse(PlatformInput.isMenuShortcutDown(withCtrl));

    System.setProperty("os.name", "Windows 11");
    assertEquals(InputEvent.CTRL_DOWN_MASK, PlatformInput.menuShortcutMask());
    assertEquals(KeyStroke.getKeyStroke(KeyEvent.VK_A, InputEvent.CTRL_DOWN_MASK), PlatformInput.menuShortcut(KeyEvent.VK_A));
    assertTrue(PlatformInput.isMenuShortcutDown(withCtrl));
    assertFalse(PlatformInput.isMenuShortcutDown(withMeta));
  }

  private MouseEvent mouse(int id, int modifiersEx, int button, boolean popupTrigger) {
    return new MouseEvent(target, id, 0L, modifiersEx, 1, 1, 1, popupTrigger, button);
  }
}
