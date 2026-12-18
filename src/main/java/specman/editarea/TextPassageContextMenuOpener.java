package specman.editarea;

import java.awt.event.MouseEvent;

import static specman.Specman.editor;

/** Opens the context menu for a text passage the user has selected, on a right click into the passage. */
public final class TextPassageContextMenuOpener {

  private TextPassageContextMenuOpener() {}

  /**
   * The menu's actions work on the focused text area, so the area gets the focus. A right click doesn't move the
   * caret by itself: Like in other editors, we do so if the click is outside the selection. The menu is for a
   * selected text passage and opens only if there is a selection, i.e. if the click was inside of it.
   */
  public static void openTextMenu(TextEditArea area, MouseEvent e) {
    area.requestFocusInWindow();
    placeCaretUnlessInSelection(area, area.viewToModel2D(e.getPoint()));
    if (hasSelection(area)) {
      TextPassageContextMenu menu = editor().textPassagePopupMenu();
      menu.init(area);
      // Not showing means headless in unit tests: The initialized menu stays operable via editor().textPassagePopupMenu()
      if (area.isShowing()) {
        menu.show(area, e.getX(), e.getY());
      }
    }
  }

  private static boolean hasSelection(TextEditArea area) {
    return area.getSelectionStart() != area.getSelectionEnd();
  }

  private static void placeCaretUnlessInSelection(TextEditArea area, int clickedPosition) {
    boolean insideSelection = clickedPosition >= area.getSelectionStart() && clickedPosition <= area.getSelectionEnd();
    if (!insideSelection) {
      area.setCaretPosition(clickedPosition);
    }
  }
}
