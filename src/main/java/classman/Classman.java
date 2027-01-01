package classman;

import classman.app.AppLanguage;
import classman.app.ClassmanFrame;
import classman.cli.ClassmanCLI;
import com.formdev.flatlaf.FlatLightLaf;

import javax.swing.SwingUtilities;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;

/** Starts Classman: opens the model file which is given as the first argument, or an empty model. With an option like
 * {@code --sanitize} as the first argument it does that operation instead of opening a window, see {@link ClassmanCLI}. With the option
 * {@value ClassmanArguments#OPEN_DIAGRAM_OPTION} and the ID of a diagram it shows this diagram right away. */
public final class Classman {
  private Classman() {
  }

  public static void main(String[] args) throws Exception {
    if (ClassmanCLI.isCLIInvocation(args)) {
      ClassmanCLI.run(args);
      return;
    }
    AppLanguage.applySaved();
    setLookAndFeel();
    ClassmanArguments arguments;
    try {
      arguments = ClassmanArguments.parse(args);
    }
    catch (IllegalArgumentException wrongArguments) {
      System.err.println(wrongArguments.getMessage());
      System.exit(1);
      return;
    }
    SwingUtilities.invokeAndWait(() -> openWindow(arguments));
  }

  private static void openWindow(ClassmanArguments arguments) {
    ClassmanFrame frame = new ClassmanFrame();
    if (arguments.modelFile() != null) {
      if (!frame.open(arguments.modelFile())) {
        System.exit(1);
      }
    }
    else {
      frame.showNewModel();
    }
    frame.setVisible(true);
    if (arguments.diagramId() != null && !frame.openDiagram(arguments.diagramId())) {
      System.err.println("The model has no diagram with the ID " + arguments.diagramId());
    }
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
