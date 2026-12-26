package classman.diagram.common.editor;

import javax.swing.SwingUtilities;
import javax.swing.text.JTextComponent;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;

/** Selects the whole text of a text field when it gets the focus, so that typing replaces it. */
public final class SelectAllOnFocus extends FocusAdapter {
  @Override
  public void focusGained(FocusEvent e) {
    JTextComponent field = (JTextComponent) e.getComponent();
    SwingUtilities.invokeLater(field::selectAll);
  }
}
