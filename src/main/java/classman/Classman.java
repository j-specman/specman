package classman;

import classman.app.ClassmanFrame;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.nio.file.Path;

/** Starts Classman: opens the model file which is given as the only argument, or an empty model. */
public final class Classman {
  private Classman() {
  }

  public static void main(String[] args) throws Exception {
    setLookAndFeel();
    SwingUtilities.invokeAndWait(() -> openWindow(args));
  }

  private static void openWindow(String[] args) {
    ClassmanFrame frame = new ClassmanFrame();
    if (args.length > 0) {
      if (!frame.open(Path.of(args[0]))) {
        System.exit(1);
      }
    }
    else {
      frame.showNewModel();
    }
    frame.setVisible(true);
  }

  private static void setLookAndFeel() {
    try {
      UIManager.setLookAndFeel(new FlatLightLaf());
    }
    catch (UnsupportedLookAndFeelException e) {
      System.err.println("Failed to initialize the look and feel");
    }
  }
}
