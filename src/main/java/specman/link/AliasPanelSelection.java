package specman.link;

import javax.swing.JComponent;

/** What the user chooses in a row of the {@link AliasPanel} besides how the link names the file, for a link which also
 * names something inside the file, like a diagram of a model. The link shown follows the choice, and the link can't be
 * confirmed before the choice is complete. */
public interface AliasPanelSelection {
  /** @return the row of the panel, which the user operates */
  JComponent component();

  /** @return the message key of the label in front of the row */
  String labelKey();

  /** @return the part of the row which has the cursor when the dialog opens */
  JComponent focusTarget();

  /** @return true if the user chose what the link needs */
  boolean isComplete();

  /** Calls the listener whenever the choice has changed, also if it was taken away. */
  void onChange(Runnable listener);

  /** Calls the listener when the user confirms the choice itself, e.g. by a double click on an entry. */
  void onActivate(Runnable listener);
}
