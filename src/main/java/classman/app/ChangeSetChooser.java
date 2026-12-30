package classman.app;

import classman.diagram.common.editor.ColorSwatchIcon;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.PaletteChangeColors;
import classman.diagram.common.render.SceneColor;
import common.changes.ChangeSetPalette;

import javax.swing.JButton;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.util.function.Consumer;

/** The button of the ribbon bar which chooses the change set: it shows the chosen one with its color, and a press opens
 * a menu with all of them, each on the pale color of its marks. */
final class ChangeSetChooser extends JButton {
  private static final int SWATCH_WIDTH = 24;
  private static final int SWATCH_HEIGHT = 12;

  private final ChangePalette palette = new ChangePalette(new PaletteChangeColors());
  private final JPopupMenu menu = new JPopupMenu();

  /** @param choose is run with the name of the change set which the user chooses */
  ChangeSetChooser(Consumer<String> choose) {
    setText(AppTexts.CHANGE_SET);
    setToolTipText(AppTexts.CHANGE_SET_TIP);
    for (String name : ChangeSetPalette.names()) {
      JMenuItem item = new JMenuItem(name, swatchOf(name));
      item.setBackground(SceneColor.parse(palette.pale(name)));
      item.setOpaque(true);
      item.addActionListener(e -> choose.accept(name));
      menu.add(item);
    }
    addActionListener(e -> menu.show(this, 0, getHeight()));
  }

  /** Shows the change set which is chosen now. */
  void show(String changeSet) {
    setIcon(swatchOf(changeSet));
    setBackground(SceneColor.parse(palette.pale(changeSet)));
    setToolTipText(AppTexts.CHANGE_SET_TIP + " (" + changeSet + ")");
  }

  private ColorSwatchIcon swatchOf(String changeSet) {
    return new ColorSwatchIcon(palette.strong(changeSet), SWATCH_WIDTH, SWATCH_HEIGHT);
  }
}
