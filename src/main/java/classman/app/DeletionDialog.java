package classman.app;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;
import com.jgoodies.forms.layout.RowSpec;

import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import java.awt.Component;
import java.awt.Font;

/** Shows what a deletion, or another change which takes more with it, takes along and lets the user go ahead or give up.
 * The window is as wide as its longest text. */
class DeletionDialog implements DeletionConfirmer {
  private static final String GAP = "6dlu";
  private static final String ROW = "pref";
  private static final int INDENT = 24;

  private final Component parent;

  DeletionDialog(Component parent) {
    this.parent = parent;
  }

  @Override
  public boolean confirm(DeletionWarning warning) {
    Object[] buttons = {warning.confirmLabel(), AppTexts.CANCEL};
    int choice = JOptionPane.showOptionDialog(parent, messageOf(warning), warning.confirmLabel(),
      JOptionPane.YES_NO_OPTION, JOptionPane.WARNING_MESSAGE, null, buttons, AppTexts.CANCEL);
    return choice == 0;
  }

  /** All texts stand in one column, so that the widest of them, whichever it is, sets the width. A column of its own for
   * the indented lines would be the only one which counts: the layout leaves out what spans several columns. */
  private JPanel messageOf(DeletionWarning warning) {
    FormLayout layout = new FormLayout("pref", ROW);
    JPanel panel = new JPanel(layout);
    JLabel question = new JLabel(warning.question());
    question.setFont(question.getFont().deriveFont(Font.BOLD));
    panel.add(question, CC.xy(1, 1));
    int row = 1;
    row = appendRow(layout, GAP, row);
    row = appendRow(layout, ROW, row);
    panel.add(new JLabel(warning.lead()), CC.xy(1, row));
    for (DeletionWarningGroup group : warning.groups()) {
      row = appendRow(layout, GAP, row);
      row = appendRow(layout, ROW, row);
      panel.add(new JLabel(group.heading()), CC.xy(1, row));
      for (String line : group.shownLines()) {
        row = appendRow(layout, ROW, row);
        panel.add(indented(line), CC.xy(1, row));
      }
    }
    return panel;
  }

  private static JLabel indented(String text) {
    JLabel label = new JLabel(text);
    label.setBorder(BorderFactory.createEmptyBorder(0, INDENT, 0, 0));
    return label;
  }

  /** @return the number of the row which was added */
  private int appendRow(FormLayout layout, String spec, int lastRow) {
    layout.appendRow(RowSpec.decode(spec));
    return lastRow + 1;
  }
}
