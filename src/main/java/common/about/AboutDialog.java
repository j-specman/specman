package common.about;

import javax.swing.JOptionPane;
import java.awt.Component;

/** The About dialog of Specman and Classman: the name of the product with its version, and the Java it runs on. */
public final class AboutDialog {
  private AboutDialog() {}

  /**
   * @param parent the window the dialog belongs to
   * @param title the title of the dialog, already translated
   * @param product the name of the product with its version, e.g. "Classman 1.0.0"
   */
  public static void show(Component parent, String title, String product) {
    String message = product + "\nJava " + System.getProperty("java.version");
    JOptionPane.showMessageDialog(parent, message, title, JOptionPane.INFORMATION_MESSAGE);
  }
}
