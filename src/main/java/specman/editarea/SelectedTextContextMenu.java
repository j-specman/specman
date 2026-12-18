package specman.editarea;

import net.atlanticbb.tantlinger.i18n.I18n;
import net.atlanticbb.tantlinger.ui.text.actions.HTMLFontColorAction;
import net.atlanticbb.tantlinger.ui.text.actions.HTMLInlineAction;
import net.atlanticbb.tantlinger.ui.text.actions.SpecmanFontSizeActionFactory;
import net.atlanticbb.tantlinger.ui.text.actions.SpecmanHTMLFontAction;
import org.bushe.swing.action.ActionList;
import org.bushe.swing.action.ActionManager;
import org.bushe.swing.action.ActionUIFactory;

import javax.swing.Action;
import javax.swing.JPopupMenu;

/**
 * The context menu for the selected text: Formatting which applies to any passage of a text, as opposed to the
 * paragraph formatting. The menu items are built from SHEF actions like the format toolbar's, so they work on the
 * focused text in the same way. As SHEF supplies these actions with their context (the focused text) and their
 * enablement, the owner of the SHEF actions has to register {@link #actions()}.
 */
public class SelectedTextContextMenu extends JPopupMenu {
  private static final I18n i18n = I18n.getInstance("net.atlanticbb.tantlinger.shef");

  private final ActionList actions = new ActionList("selected-text-actions");

  public SelectedTextContextMenu() {
    addInlineStyle(HTMLInlineAction.BOLD);
    addInlineStyle(HTMLInlineAction.ITALIC);
    addInlineStyle(HTMLInlineAction.UNDERLINE);
    addSeparator();
    addFontSizeMenu();
    addItem(new HTMLFontColorAction());
    addItem(new SpecmanHTMLFontAction());
  }

  /** The actions behind the menu items, which SHEF has to update on every change of the focused text. */
  public ActionList actions() {
    return actions;
  }

  private void addInlineStyle(int style) {
    Action action = new HTMLInlineAction(style);
    action.putValue(ActionManager.BUTTON_TYPE, ActionManager.BUTTON_TYPE_VALUE_TOGGLE);
    addItem(action);
  }

  private void addFontSizeMenu() {
    ActionList fontSizeActions = SpecmanFontSizeActionFactory.createFontSizeActionList();
    actions.addAll(fontSizeActions);
    add(ActionUIFactory.getInstance().createMenu(i18n.str("size"), fontSizeActions));
  }

  private void addItem(Action action) {
    actions.add(action);
    add(ActionUIFactory.getInstance().createMenuItem(action));
  }
}
