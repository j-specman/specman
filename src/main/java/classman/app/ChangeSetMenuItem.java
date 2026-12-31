package classman.app;

import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.SceneColor;
import common.changes.DotIcon;

import javax.swing.JMenuItem;
import java.util.function.Consumer;

/** An entry of a menu which lists change sets: the name with a dot in the color of the change set, on the pale color of
 * its marks. */
final class ChangeSetMenuItem extends JMenuItem {

  /** @param choose is run with the name of the change set when the user picks the entry */
  ChangeSetMenuItem(String changeSet, ChangePalette palette, Consumer<String> choose) {
    super(changeSet, dotOf(changeSet, palette));
    setBackground(SceneColor.parse(palette.pale(changeSet)));
    setOpaque(true);
    addActionListener(e -> choose.accept(changeSet));
  }

  static DotIcon dotOf(String changeSet, ChangePalette palette) {
    return new DotIcon(SceneColor.parse(palette.strong(changeSet)));
  }
}
