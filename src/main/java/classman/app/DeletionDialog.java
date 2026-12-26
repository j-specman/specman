package classman.app;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import com.jgoodies.forms.layout.RowSpec;

import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Font;

/** Shows what a deletion takes along and lets the user delete anyway or give up. */
class DeletionDialog implements DeletionConfirmer {
  private static final String GAP = "6dlu";
  private static final String ROW = "pref";

  private final Component parent;

  DeletionDialog(Component parent) {
    this.parent = parent;
  }

  @Override
  public boolean confirm(DeletionWarning warning) {
    Object[] buttons = {AppTexts.DELETE, AppTexts.CANCEL};
    int choice = JOptionPane.showOptionDialog(parent, messageOf(warning), AppTexts.DELETE,
      JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, buttons, AppTexts.CANCEL);
    return choice == 0;
  }

  private JPanel messageOf(DeletionWarning warning) {
    FormLayout layout = new FormLayout("12dlu, pref", ROW);
    JPanel panel = new JPanel(layout);
    JLabel question = new JLabel(warning.question());
    question.setFont(question.getFont().deriveFont(Font.BOLD));
    panel.add(question, CC.xyw(1, 1, 2));
    int row = 1;
    row = appendRow(layout, GAP, row);
    row = appendRow(layout, ROW, row);
    panel.add(new JLabel(AppTexts.DELETION_ALSO), CC.xyw(1, row, 2));
    for (DeletionWarningGroup group : warning.groups()) {
      row = appendRow(layout, GAP, row);
      row = appendRow(layout, ROW, row);
      panel.add(new JLabel(group.heading()), CC.xyw(1, row, 2));
      for (String line : group.shownLines()) {
        row = appendRow(layout, ROW, row);
        panel.add(new JLabel(line), CC.xy(2, row));
      }
    }
    return panel;
  }

  /** @return the number of the row which was added */
  private int appendRow(FormLayout layout, String spec, int lastRow) {
    layout.appendRow(RowSpec.decode(spec));
    return lastRow + 1;
  }
}
