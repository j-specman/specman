package classman.app;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JLabel;
import javax.swing.JPanel;

/** The head of a tab of an open diagram: its name, a button which opens it in a window of its own, and a button which
 * closes it. */
class DiagramTab extends JPanel {
  private static final String CLOSE_ICON = "images/svg/material/cancel.svg";
  private static final String DETACH_ICON = "images/svg/material/open_in_own_window.svg";

  DiagramTab(String title, Runnable onDetach, Runnable onClose) {
    super(new FormLayout("pref, 8px, pref, 2px, pref", "pref"));
    setOpaque(false);
    add(new JLabel(title), CC.xy(1, 1));
    add(new SmallIconButton(DETACH_ICON, AppTexts.DETACH_DIAGRAM, onDetach), CC.xy(3, 1));
    add(new SmallIconButton(CLOSE_ICON, AppTexts.CLOSE_DIAGRAM, onClose), CC.xy(5, 1));
  }
}
