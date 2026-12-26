package common.input;

import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;

/** Does something when the user closes a window, for windows which don't close themselves then. */
public class WindowClosingListener extends WindowAdapter {
  private final Runnable onClosing;

  public WindowClosingListener(Runnable onClosing) {
    this.onClosing = onClosing;
  }

  @Override
  public void windowClosing(WindowEvent event) {
    onClosing.run();
  }
}
