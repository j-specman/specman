package specman.ops.buttons;

import specman.*;

import javax.swing.*;
import java.awt.*;

import static specman.i18n.Messages.i18n;

/** Shows the whole diagram scaled down in a window of its own, which can be resized. The picture always fits the window. */
public class BirdsViewSpecmanOpButton extends AbstractSpecmanOpButton {
  /** The window opens with the diagram at a quarter of its size. */
  private static final int INITIAL_SCALE_DIVISOR = 4;
  private static final Dimension MIN_SIZE = new Dimension(200, 150);

  public BirdsViewSpecmanOpButton(Specman specman) {
    super(specman);
  }

  @Override
  void execute() throws EditException {
    Image image = getBirdsViewImage();
    if (image == null) {
      return;
    }
    Window owner = SwingUtilities.getWindowAncestor(this);
    JDialog dialog = new JDialog(owner, i18n(DiagramToolBar.BIRDSVIEW_BUTTON));
    dialog.setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    dialog.getContentPane().add(new ScaledImagePanel(image));
    dialog.getContentPane().setPreferredSize(initialSize(image));
    dialog.setMinimumSize(MIN_SIZE);
    dialog.pack();
    dialog.setLocationRelativeTo(owner);
    dialog.setVisible(true);
  }

  /** The picture size at which the window opens: a quarter of the diagram. */
  private static Dimension initialSize(Image image) {
    return new Dimension(
      Math.max(1, image.getWidth(null) / INITIAL_SCALE_DIVISOR),
      Math.max(1, image.getHeight(null) / INITIAL_SCALE_DIVISOR));
  }

  private Image getBirdsViewImage() {
    JPanel container = getHauptSequenzContainer();
    if (container == null || container.getWidth() <= 0 || container.getHeight() <= 0) {
      return null;
    }
    Image image = createDiagramImage(container.getWidth(), container.getHeight());
    Graphics g = image.getGraphics();
    try {
      // printAll instead of paint: it doesn't paint through the RepaintManager's shared buffer, which the live window needs
      container.printAll(g);
    }
    finally {
      g.dispose();
    }
    return image;
  }

  /** Draws the image as large as the panel allows, keeping the aspect ratio, centered. */
  private static class ScaledImagePanel extends JPanel {
    private final Image image;

    ScaledImagePanel(Image image) {
      this.image = image;
      setBackground(Color.WHITE);
    }

    @Override
    protected void paintComponent(Graphics g) {
      super.paintComponent(g);
      int width = image.getWidth(null);
      int height = image.getHeight(null);
      double factor = Math.min((double) getWidth() / width, (double) getHeight() / height);
      int scaledWidth = (int) (width * factor);
      int scaledHeight = (int) (height * factor);
      if (scaledWidth <= 0 || scaledHeight <= 0) {
        return;
      }
      Graphics2D g2 = (Graphics2D) g.create();
      try {
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        g2.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        g2.drawImage(image, (getWidth() - scaledWidth) / 2, (getHeight() - scaledHeight) / 2, scaledWidth, scaledHeight, null);
      }
      finally {
        g2.dispose();
      }
    }
  }

}
