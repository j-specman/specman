package specman.link.classman;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import java.awt.BorderLayout;
import java.awt.Color;
import java.awt.Component;
import java.io.Serial;

/** Shows a diagram in the list to choose from: the name, and the kind at the right in a pale color. The ID is the tooltip,
 * which tells apart diagrams with the same name. */
final class ClassmanDiagramRenderer extends JPanel implements ListCellRenderer<ClassmanDiagramEntry> {
  @Serial
  private static final long serialVersionUID = 1L;

  private static final int GAP = 12;
  private static final int PADDING = 2;
  private static final Color KIND_COLOR = new Color(120, 120, 120);

  private final JLabel nameLabel = new JLabel();
  private final JLabel kindLabel = new JLabel();

  ClassmanDiagramRenderer() {
    super(new BorderLayout(GAP, 0));
    setBorder(BorderFactory.createEmptyBorder(PADDING, PADDING, PADDING, PADDING));
    add(nameLabel, BorderLayout.CENTER);
    add(kindLabel, BorderLayout.EAST);
  }

  @Override
  public Component getListCellRendererComponent(JList<? extends ClassmanDiagramEntry> list, ClassmanDiagramEntry entry,
                                                int index, boolean isSelected, boolean cellHasFocus) {
    nameLabel.setText(entry.name());
    kindLabel.setText(entry.kindText());
    setToolTipText(entry.id());
    setBackground(isSelected ? list.getSelectionBackground() : list.getBackground());
    nameLabel.setForeground(isSelected ? list.getSelectionForeground() : list.getForeground());
    kindLabel.setForeground(isSelected ? list.getSelectionForeground() : KIND_COLOR);
    return this;
  }
}
