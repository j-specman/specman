package classman.diagram.common.editor;

import javax.swing.JCheckBoxMenuItem;
import javax.swing.JPopupMenu;

/** The menu of a text which the user can move along its line, which only gives the text back to the layout. The entry
 * is checked while the layout places the text, and can't be chosen then. */
public class TextPlaceContextMenu extends JPopupMenu {

  /** @param hasFixedPlace true if the user has put the text somewhere
   * @param resetPlace gives the text back to the layout
   * @param showDiagram shows the diagram as the editing has it now */
  public TextPlaceContextMenu(boolean hasFixedPlace, Runnable resetPlace, EditorTexts texts, Runnable showDiagram) {
    JCheckBoxMenuItem automatic = new JCheckBoxMenuItem(texts.get("menu.text.position.automatic"), !hasFixedPlace);
    Can.IF(hasFixedPlace, texts.get("reason.text.position.automatic")).applyTo(automatic);
    automatic.addActionListener(e -> {
      resetPlace.run();
      showDiagram.run();
    });
    add(automatic);
  }
}
