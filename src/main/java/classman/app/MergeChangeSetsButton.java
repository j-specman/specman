package classman.app;

import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.PaletteChangeColors;
import common.changes.ChangeSetPalette;
import common.graphics.SvgIcons;
import common.graphics.ToolbarIcons;

import javax.swing.JButton;
import javax.swing.JPopupMenu;
import java.awt.Insets;

/** The button of the ribbon bar which merges another change set into the chosen one, as in Specman: a press opens a menu
 * with all other change sets, and the one the user picks gives all its marks to the chosen change set. */
final class MergeChangeSetsButton extends JButton {
  private final ChangePalette palette = new ChangePalette(new PaletteChangeColors());
  private final ChangeModeActions changes;

  MergeChangeSetsButton(ChangeModeActions changes) {
    this.changes = changes;
    setIcon(SvgIcons.read(ToolbarIcons.MERGE_CHANGE_SETS, ToolbarIcons.SIZE_TOOLBAR));
    setMargin(new Insets(0, 0, 0, 0));
    setToolTipText(AppTexts.MERGE_CHANGE_SETS_TIP);
    addActionListener(e -> menu().show(this, 0, getHeight()));
  }

  private JPopupMenu menu() {
    JPopupMenu menu = new JPopupMenu();
    for (String name : ChangeSetPalette.names()) {
      if (!name.equals(changes.changeSet())) {
        menu.add(new ChangeSetMenuItem(name, palette, changes::merge));
      }
    }
    return menu;
  }
}
