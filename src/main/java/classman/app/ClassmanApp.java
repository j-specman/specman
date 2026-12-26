package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import java.nio.file.Path;

/** Starts Classman: opens the model file which is given as the only argument, or an empty model. */
public final class ClassmanApp {
  private ClassmanApp() {
  }

  public static void main(String[] args) {
    SwingUtilities.invokeLater(() -> start(args));
  }

  private static void start(String[] args) {
    setLookAndFeel();
    ClassmanFrame frame = new ClassmanFrame();
    if (args.length > 0) {
      Path file = Path.of(args[0]);
      ClassmanModel_LIMO model = ModelFileOpener.load(frame, file);
      if (model == null) {
        System.exit(1);
      }
      frame.showModel(model, file);
    }
    else {
      frame.showModel(new ClassmanModel_LIMO(AppTexts.NEW_MODEL_NAME), null);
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
