package common.toolbar;

import javax.swing.Icon;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.ListCellRenderer;
import java.awt.Component;

/** Gives a combo box of a toolbar an icon in front of the selected entry. */
public final class ComboBoxIcon {
  private ComboBoxIcon() {}

  /** The closed combo box shows the icon in front of the selected entry instead of a label next to it, the opened list
   * shows the entries only. */
  public static <E> void showWhenClosed(JComboBox<E> comboBox, Icon icon) {
    ListCellRenderer<? super E> defaultRenderer = comboBox.getRenderer();
    comboBox.setRenderer((list, value, index, isSelected, cellHasFocus) -> {
      Component component = defaultRenderer.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
      if (component instanceof JLabel label) {
        // index -1 is the closed combo box; the renderer is shared with the list, so the icon is reset there
        label.setIcon(index == -1 ? icon : null);
      }
      return component;
    });
  }
}
