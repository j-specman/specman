package specman.editarea;

import javax.swing.JPopupMenu;
import java.awt.event.MouseEvent;

import static specman.Specman.editor;

/** Opens the context menu for the selected text on a right click into a text. */
public final class SelectedTextContextMenuOpener {

  private SelectedTextContextMenuOpener() {}

  /**
   * The menu's actions work on the focused text area, so the area gets the focus. A right click doesn't move the
   * caret by itself: Like in other editors, we do so if the click is outside the selection, otherwise the menu
   * works on the selected text.
   */
  public static void openTextMenu(TextEditArea area, MouseEvent e) {
    area.requestFocusInWindow();
    placeCaretUnlessInSelection(area, area.viewToModel2D(e.getPoint()));
    // Not showing means headless in unit tests: The menu stays operable via editor().textPopupMenu()
    if (area.isShowing()) {
      JPopupMenu popup = editor().textPopupMenu();
      popup.show(area, e.getX(), e.getY());
    }
  }

  private static void placeCaretUnlessInSelection(TextEditArea area, int clickedPosition) {
    boolean insideSelection = clickedPosition >= area.getSelectionStart() && clickedPosition <= area.getSelectionEnd();
    if (!insideSelection) {
      area.setCaretPosition(clickedPosition);
    }
  }
}
