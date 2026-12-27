package classman.app;

import classman.app.tree.NameCheck;
import classman.diagram.common.editor.EditorTexts;
import classman.model.live.Stereotype_LIMO;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.UIManager;
import java.awt.Window;
import java.util.Locale;

/** The window in which the user changes the properties of a stereotype, see {@link StereotypePanel}. It is modal. OK can't
 * be pressed while the name is refused, and the reason is shown in the window. */
class StereotypeDialog extends JDialog {
  private final StereotypePanel panel;
  private final JButton okButton = new JButton(UIManager.getString("OptionPane.okButtonText"));
  private StereotypeProperties result;

  private StereotypeDialog(Window owner, Stereotype_LIMO stereotype, NameCheck nameCheck) {
    super(owner, AppTexts.stereotypeTitle(stereotype.name.get()), ModalityType.APPLICATION_MODAL);
    panel = new StereotypePanel(stereotype, nameCheck, new EditorTexts(Locale.ENGLISH));
    setLayout(new FormLayout("fill:pref:grow", "pref, 8px, pref, 12px"));
    add(panel, CC.xy(1, 1));
    add(buttons(), CC.xy(1, 3));
    panel.whenValidityMayHaveChanged(this::showValidity);
    showValidity();
    setResizable(false);
    pack();
    setLocationRelativeTo(owner);
  }

  /** Shows the dialog and waits for the user.
   * @return what the user has chosen, null if the user gives up */
  static StereotypeProperties choose(Window owner, Stereotype_LIMO stereotype, NameCheck nameCheck) {
    StereotypeDialog dialog = new StereotypeDialog(owner, stereotype, nameCheck);
    dialog.setVisible(true);
    return dialog.result;
  }

  private JPanel buttons() {
    JPanel buttons = new JPanel(new FormLayout("fill:pref:grow, pref, 6px, pref, 12px", "pref"));
    okButton.addActionListener(e -> {
      result = panel.properties();
      dispose();
    });
    JButton cancel = new JButton(UIManager.getString("OptionPane.cancelButtonText"));
    cancel.addActionListener(e -> dispose());
    buttons.add(okButton, CC.xy(2, 1));
    buttons.add(cancel, CC.xy(4, 1));
    getRootPane().setDefaultButton(okButton);
    return buttons;
  }

  private void showValidity() {
    okButton.setEnabled(panel.isAcceptable());
  }
}
