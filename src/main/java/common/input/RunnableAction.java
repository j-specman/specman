package common.input;

import javax.swing.AbstractAction;
import java.awt.event.ActionEvent;

/** An action which runs a piece of work, to bind it to a key stroke in an action map. */
public class RunnableAction extends AbstractAction {
  private final Runnable work;

  public RunnableAction(Runnable work) {
    this.work = work;
  }

  @Override
  public void actionPerformed(ActionEvent e) {
    work.run();
  }
}
