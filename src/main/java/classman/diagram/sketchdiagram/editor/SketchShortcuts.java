package classman.diagram.sketchdiagram.editor;

import common.input.UiInputConventions;

import javax.swing.KeyStroke;
import java.awt.event.InputEvent;
import java.awt.event.KeyEvent;

import static common.input.UiInputConventions.menuShortcut;

/** The keys of the operations on the clipboard, on groups and on the order, which the window binds and the menu shows. */
final class SketchShortcuts {
    static final KeyStroke CUT = menuShortcut(KeyEvent.VK_X);
    static final KeyStroke COPY = menuShortcut(KeyEvent.VK_C);
    static final KeyStroke PASTE = menuShortcut(KeyEvent.VK_V);
    static final KeyStroke GROUP = menuShortcut(KeyEvent.VK_G);
    static final KeyStroke UNGROUP = menuShortcut(KeyEvent.VK_G, InputEvent.SHIFT_DOWN_MASK);
    static final KeyStroke FORWARD = menuShortcut(KeyEvent.VK_UP);
    static final KeyStroke BACKWARD = menuShortcut(KeyEvent.VK_DOWN);
    static final KeyStroke TO_FRONT = menuShortcut(KeyEvent.VK_UP, InputEvent.SHIFT_DOWN_MASK);
    static final KeyStroke TO_BACK = menuShortcut(KeyEvent.VK_DOWN, InputEvent.SHIFT_DOWN_MASK);

    private SketchShortcuts() {
    }
}
