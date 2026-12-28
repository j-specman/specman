package classman.app;

import classman.model.v001.shared.Metaclass_V001;

import javax.swing.BorderFactory;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JLabel;
import javax.swing.JList;
import java.awt.Component;

/** Shows a metaclass by its UML name. In the opened list it is indented by its depth in the hierarchy, in the closed box
 * it stands at the left edge. */
class MetaclassItemRenderer extends DefaultListCellRenderer {
  private static final int INDENT_PER_LEVEL = 16;

  @Override
  public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                                                boolean cellHasFocus) {
    JLabel label = (JLabel) super.getListCellRendererComponent(list, value, index, isSelected, cellHasFocus);
    Metaclass_V001 metaclass = (Metaclass_V001) value;
    label.setText(metaclass == null ? "" : metaclass.umlName);
    int indent = index < 0 || metaclass == null ? 0 : depthOf(metaclass) * INDENT_PER_LEVEL;
    label.setBorder(BorderFactory.createEmptyBorder(1, 2 + indent, 1, 2));
    return label;
  }

  private static int depthOf(Metaclass_V001 metaclass) {
    int depth = 0;
    for (Metaclass_V001 parent = metaclass.parent; parent != null; parent = parent.parent) {
      depth++;
    }
    return depth;
  }
}
