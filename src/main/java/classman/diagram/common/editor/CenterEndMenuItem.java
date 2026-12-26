package classman.diagram.common.editor;

import javax.swing.JMenuItem;

/** The menu entry which links the end of a line to the center of its box again. If the user may not, it is there but
 * can't be chosen, and its tooltip says why. */
public class CenterEndMenuItem extends JMenuItem {

  /** @param can whether the end is fixed at a point right now
   * @param centerEnd links the end to the center, and shows the diagram as it is now */
  public CenterEndMenuItem(EditorTexts texts, Can can, Runnable centerEnd) {
    super(texts.get("menu.line.end.center"));
    can.applyTo(this);
    addActionListener(e -> centerEnd.run());
  }
}
