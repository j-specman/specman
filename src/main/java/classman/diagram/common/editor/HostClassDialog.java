package classman.diagram.common.editor;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.BorderFactory;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComponent;
import javax.swing.JDialog;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTextField;
import javax.swing.KeyStroke;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import java.awt.Dimension;
import java.awt.Window;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;
import java.util.Locale;

/** The dialog in which the user chooses one of the classes which the host keeps. A field narrows the list down to the
 * classes whose name contains what is typed. */
public class HostClassDialog extends JDialog {
  private static final int LIST_ROWS = 12;
  private static final int LIST_WIDTH = 320;

  private final List<HostClass> classes;
  private final JTextField filter = new JTextField();
  private final DefaultListModel<HostClass> shown = new DefaultListModel<>();
  private final JList<HostClass> list = new JList<>(shown);
  private final JButton okButton = new JButton(UIManager.getString("OptionPane.okButtonText"));
  private HostClass result;

  public HostClassDialog(Window owner, List<HostClass> classes, EditorTexts texts) {
    super(owner, texts.get("class.choice.title"), ModalityType.APPLICATION_MODAL);
    this.classes = classes;
    list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    list.setVisibleRowCount(LIST_ROWS);
    list.addMouseListener(new MouseAdapter() {
      @Override
      public void mouseClicked(MouseEvent e) {
        if (e.getClickCount() == 2 && list.getSelectedValue() != null) {
          accept();
        }
      }
    });
    list.addListSelectionListener(e -> okButton.setEnabled(list.getSelectedValue() != null));
    filter.getDocument().addDocumentListener(new DocumentChangeAdapter(this::showMatching));
    filter.addActionListener(e -> accept());
    okButton.addActionListener(e -> accept());
    JButton cancelButton = new JButton(UIManager.getString("OptionPane.cancelButtonText"));
    cancelButton.addActionListener(e -> dispose());
    getRootPane().registerKeyboardAction(e -> dispose(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
      JComponent.WHEN_IN_FOCUSED_WINDOW);
    getRootPane().setDefaultButton(okButton);
    setContentPane(content(texts, cancelButton));
    showMatching();
    pack();
    setLocationRelativeTo(owner);
  }

  private JPanel content(EditorTexts texts, JButton cancelButton) {
    JPanel content = new JPanel(new FormLayout("pref, 8px, fill:pref:grow",
      "pref, 8px, fill:pref:grow, 12px, pref"));
    content.setBorder(BorderFactory.createEmptyBorder(12, 12, 12, 12));
    JScrollPane scrollPane = new JScrollPane(list);
    scrollPane.setPreferredSize(new Dimension(LIST_WIDTH, scrollPane.getPreferredSize().height));
    content.add(new JLabel(texts.get("class.choice.filter")), CC.xy(1, 1));
    content.add(filter, CC.xy(3, 1));
    content.add(scrollPane, CC.xyw(1, 3, 3));
    JPanel buttons = new JPanel(new FormLayout("fill:pref:grow, pref, 8px, pref", "pref"));
    buttons.add(okButton, CC.xy(2, 1));
    buttons.add(cancelButton, CC.xy(4, 1));
    content.add(buttons, CC.xyw(1, 5, 3));
    return content;
  }

  private void showMatching() {
    String wanted = filter.getText().trim().toLowerCase(Locale.ROOT);
    shown.clear();
    for (HostClass hostClass : classes) {
      if (hostClass.name().toLowerCase(Locale.ROOT).contains(wanted)) {
        shown.addElement(hostClass);
      }
    }
    if (!shown.isEmpty()) {
      list.setSelectedIndex(0);
    }
    okButton.setEnabled(!shown.isEmpty());
  }

  private void accept() {
    result = list.getSelectedValue();
    if (result != null) {
      dispose();
    }
  }

  /** Shows the dialog and waits for the user.
   * @return the class the user has chosen, null if the user cancels */
  public HostClass choose() {
    setVisible(true);
    return result;
  }
}
