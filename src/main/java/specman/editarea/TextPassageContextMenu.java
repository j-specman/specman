package specman.editarea;

import net.atlanticbb.tantlinger.i18n.I18n;
import net.atlanticbb.tantlinger.ui.text.actions.HTMLFontColorAction;
import net.atlanticbb.tantlinger.ui.text.actions.HTMLInlineAction;
import net.atlanticbb.tantlinger.ui.text.actions.SpecmanFontSizeActionFactory;
import net.atlanticbb.tantlinger.ui.text.actions.SpecmanHTMLFontAction;
import org.bushe.swing.action.ActionList;
import org.bushe.swing.action.ActionManager;
import org.bushe.swing.action.ActionUIFactory;
import specman.editarea.markups.TextPassage;
import specman.i18n.IMenuItem;

import javax.swing.Action;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import static specman.Specman.editor;

/**
 * The context menu for a text passage the user has selected: Formatting which applies to any passage of a text, as
 * opposed to the paragraph formatting, and below a separator the items concerning the changes in the passage.
 * The formatting items are built from SHEF actions like the format toolbar's, so they work on the focused text in
 * the same way. As SHEF supplies these actions with their context (the focused text) and their enablement, the owner
 * of the SHEF actions has to register {@link #actions()}. The change items are enabled by {@link #init}.
 */
public class TextPassageContextMenu extends JPopupMenu {
  public static final String MARK_ADDED_ITEM = "menu.context.mark.added";

  private static final I18n i18n = I18n.getInstance("net.atlanticbb.tantlinger.shef");

  private final ActionList actions = new ActionList("text-passage-actions");
  private final JMenuItem markAdded;
  private TextEditArea currentText;
  private TextPassage currentPassage;

  public TextPassageContextMenu() {
    addInlineStyle(HTMLInlineAction.BOLD);
    addInlineStyle(HTMLInlineAction.ITALIC);
    addInlineStyle(HTMLInlineAction.UNDERLINE);
    addSeparator();
    addFontSizeMenu();
    addItem(new HTMLFontColorAction());
    addItem(new SpecmanHTMLFontAction());
    addSeparator();
    markAdded = createMarkAddedItem();
  }

  /** The actions behind the formatting items, which SHEF has to update on every change of the focused text. */
  public ActionList actions() {
    return actions;
  }

  /** Prepares the menu for the passage which is selected in the text right now. */
  public void init(TextEditArea text) {
    currentText = text;
    currentPassage = text.selectedPassage();
    markAdded.setEnabled(text.allowsMarkAsAdded(currentPassage));
  }

  private JMenuItem createMarkAddedItem() {
    JMenuItem item = new IMenuItem(MARK_ADDED_ITEM);
    item.addActionListener(e -> editor().markTextPassageAsAddedADBL(currentText, currentPassage));
    add(item);
    return item;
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
