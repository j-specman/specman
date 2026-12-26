package classman.diagram.sketchdiagram.editor;

import javax.swing.JMenu;
import javax.swing.MenuSelectionManager;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;

/** A menu entry like those of PowerPoint for "Bring to front": a click on the entry does its own operation. The submenu
 * with that operation and its variants (and their keys) opens only when the mouse reaches the arrow at the right edge,
 * so that the user who wants the usual operation is not disturbed by it. */
class SplitMenu extends JMenu {
    /** The width at the right edge in which the submenu opens, and in which a click does not do the operation. */
    static final int ARROW_ZONE = 28;

    private boolean isPointerLeftOfArrow;

    /** @param operation what a click on the entry itself does, after which the menu is closed */
    SplitMenu(String text, Runnable operation) {
        super(text);
        MouseAdapter pointer = new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                pointerMoved(e);
            }

            @Override
            public void mouseMoved(MouseEvent e) {
                pointerMoved(e);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                isPointerLeftOfArrow = false;
            }

            @Override
            public void mouseClicked(MouseEvent e) {
                if (isOnOperation(e)) {
                    e.consume();
                    MenuSelectionManager.defaultManager().clearSelectedPath();
                    operation.run();
                }
            }
        };
        addMouseListener(pointer);
        addMouseMotionListener(pointer);
    }

    /** The submenu doesn't open while the mouse is on the entry left of the arrow; the keyboard opens it as usual. */
    @Override
    public void setPopupMenuVisible(boolean isVisible) {
        if (isVisible && isPointerLeftOfArrow) {
            return;
        }
        super.setPopupMenuVisible(isVisible);
    }

    private void pointerMoved(MouseEvent e) {
        isPointerLeftOfArrow = isOnOperation(e);
        if (!isPointerLeftOfArrow && isSelected()) {
            setPopupMenuVisible(true);
        }
    }

    private boolean isOnOperation(MouseEvent e) {
        return e.getX() >= 0 && e.getX() < getWidth() - ARROW_ZONE && e.getY() >= 0 && e.getY() < getHeight();
    }
}
