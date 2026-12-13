package classman.sketchdiagram.editor;

import common.PlatformInput;

import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

/** The keys of the operations on the clipboard, on groups and on the order, which the window binds and the menu shows. */
final class SketchShortcuts {
    static final KeyStroke CUT = PlatformInput.menuShortcut(KeyEvent.VK_X);
    static final KeyStroke COPY = PlatformInput.menuShortcut(KeyEvent.VK_C);
    static final KeyStroke PASTE = PlatformInput.menuShortcut(KeyEvent.VK_V);
    static final KeyStroke GROUP = PlatformInput.menuShortcut(KeyEvent.VK_G);
    static final KeyStroke UNGROUP = PlatformInput.menuShortcut(KeyEvent.VK_G, InputEvent.SHIFT_DOWN_MASK);
    static final KeyStroke FORWARD = PlatformInput.menuShortcut(KeyEvent.VK_UP);
    static final KeyStroke BACKWARD = PlatformInput.menuShortcut(KeyEvent.VK_DOWN);
    static final KeyStroke TO_FRONT = PlatformInput.menuShortcut(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK);
    static final KeyStroke TO_BACK = PlatformInput.menuShortcut(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK);

    private SketchShortcuts() {
    }
}
