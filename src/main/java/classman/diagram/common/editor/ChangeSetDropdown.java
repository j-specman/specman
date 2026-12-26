package classman.diagram.common.editor;

import javax.swing.DefaultButtonModel;
import javax.swing.JPopupMenu;
import java.util.List;

/** The button which chooses the change set, built like the buttons of the palette which offer several kinds: the current
 * choice is shown with its color, and a press anywhere on the button opens the menu with all of them. It is not a switch,
 * so it is never pressed in. */
class ChangeSetDropdown extends DropdownArrowButton {
  private final JPopupMenu menu;
  private final List<String> names;

  /** @param menu the menu with an item for each change set
   * @param names the names of the change sets, which the button may show */
  ChangeSetDropdown(JPopupMenu menu, List<String> names) {
    this.menu = menu;
    this.names = List.copyOf(names);
    setModel(new DefaultButtonModel());
    addActionListener(e -> openMenu());
  }

  @Override
  protected void openMenu() {
    menu.show(this, getWidth(), 0);
  }

  @Override
  protected List<String> possibleTexts() {
    return names;
  }
}
