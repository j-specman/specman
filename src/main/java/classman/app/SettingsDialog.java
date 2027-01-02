package classman.app;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JSeparator;
import javax.swing.UIManager;
import java.awt.Window;

/** The window in which the user chooses the settings of the application, see {@link SettingsPanel}, built as the one of
 * Specman: a line between the form and the buttons, which are at the right. It is modal. When the user chose another
 * language, it tells that the language changes with the next start. */
final class SettingsDialog extends JDialog {
  private static final String BUTTON_GAP = "5px";

  private final SettingsPanel panel;

  private SettingsDialog(Window owner, WorkingCopySettings workingCopy, AppLanguage language) {
    super(owner, AppTexts.SETTINGS, ModalityType.APPLICATION_MODAL);
    panel = new SettingsPanel(workingCopy, language);
    setLayout(new FormLayout("fill:pref:grow", "pref, pref, pref"));
    add(panel, CC.xy(1, 1));
    add(new JSeparator(), CC.xy(1, 2));
    add(buttons(), CC.xy(1, 3));
    pack();
    setResizable(false);
    setLocationRelativeTo(owner);
  }

  static void show(Window owner, WorkingCopySettings workingCopy, AppLanguage language) {
    new SettingsDialog(owner, workingCopy, language).setVisible(true);
  }

  private JPanel buttons() {
    JPanel buttons = new JPanel(new FormLayout("fill:pref:grow, pref, " + BUTTON_GAP + ", pref, " + BUTTON_GAP,
      BUTTON_GAP + ", pref, " + BUTTON_GAP));
    JButton ok = new JButton(UIManager.getString("OptionPane.okButtonText"));
    ok.addActionListener(e -> {
      boolean isLanguageChanged = panel.apply();
      dispose();
      if (isLanguageChanged) {
        JOptionPane.showMessageDialog(getOwner(), AppTexts.SETTINGS_LANGUAGE_RESTART);
      }
    });
    JButton cancel = new JButton(UIManager.getString("OptionPane.cancelButtonText"));
    cancel.addActionListener(e -> dispose());
    buttons.add(ok, CC.xy(2, 2));
    buttons.add(cancel, CC.xy(4, 2));
    getRootPane().setDefaultButton(ok);
    return buttons;
  }
}
