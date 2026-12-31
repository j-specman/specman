package classman.app;

import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.PaletteChangeColors;
import classman.diagram.common.render.SceneColor;
import common.changes.ChangeSetPalette;
import common.changes.DotIcon;

import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import java.awt.Dimension;
import java.awt.Insets;
import java.util.function.Consumer;

/** The button of the ribbon bar which chooses the change set, as in Specman: a dot in the color of the chosen one, the
 * label and a dropdown arrow on its pale color. A press opens a menu with all change sets, each on the pale color of its
 * marks. */
final class ChangeSetChooser extends JButton {
  private final ChangePalette palette = new ChangePalette(new PaletteChangeColors());
  private final JPopupMenu menu = new JPopupMenu();
  /** The button stands next to combo boxes, so it is as high as they are. */
  private final int comboBoxHeight = new JComboBox<>().getPreferredSize().height;

  /** @param choose is run with the name of the change set which the user chooses */
  ChangeSetChooser(Consumer<String> choose) {
    setText(AppTexts.CHANGE_SET + " ▾");
    setToolTipText(AppTexts.CHANGE_SET_TIP);
    setMargin(new Insets(0, 4, 0, 4));
    for (String name : ChangeSetPalette.names()) {
      JMenuItem item = new JMenuItem(name, dotOf(name));
      item.setBackground(SceneColor.parse(palette.pale(name)));
      item.setOpaque(true);
      item.addActionListener(e -> choose.accept(name));
      menu.add(item);
    }
    addActionListener(e -> menu.show(this, 0, getHeight()));
  }

  /** Shows the change set which is chosen now. */
  void show(String changeSet) {
    setIcon(dotOf(changeSet));
    setBackground(SceneColor.parse(palette.pale(changeSet)));
    setToolTipText(AppTexts.CHANGE_SET_TIP + " (" + changeSet + ")");
  }

  @Override
  public Dimension getPreferredSize() {
    Dimension size = super.getPreferredSize();
    return new Dimension(size.width, Math.max(size.height, comboBoxHeight));
  }

  private DotIcon dotOf(String changeSet) {
    return new DotIcon(SceneColor.parse(palette.strong(changeSet)));
  }
}
