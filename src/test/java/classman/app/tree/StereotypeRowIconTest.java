package classman.app.tree;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.tree.DefaultMutableTreeNode;
import java.awt.Color;
import java.awt.Dimension;
import java.awt.image.BufferedImage;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A stereotype with an icon shows the icon behind its name in the profile tree. */
class StereotypeRowIconTest {
  private static final String BLACK_SQUARE =
    "<svg xmlns=\"http://www.w3.org/2000/svg\" width=\"16\" height=\"16\"><rect width=\"16\" height=\"16\" fill=\"#000000\"/></svg>";

  private final ElementTreeCellRenderer renderer = new ElementTreeCellRenderer();
  private ElementTree tree;
  private Stereotype_LIMO entity;
  private Stereotype_LIMO service;

  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    entity = model.createStereotype("7b2f90c1", "Entity");
    service = model.createStereotype("7b2f90c2", "Service");
    tree = new ElementTree(false);
    tree.setModel(new ProfileTreeModel(model, "Profile"));
  }

  private JComponent rowOf(Stereotype_LIMO stereotype) {
    return (JComponent) renderer.getTreeCellRendererComponent(tree, new DefaultMutableTreeNode(stereotype), false, false,
      true, 0, false);
  }

  /** The row is wider by the icon and the gap before it, which the tree needs to give the row room. */
  @Test
  void rowWithIconIsWiderByTheIcon() {
    int widthWithout = rowOf(service).getPreferredSize().width;
    entity.icon.set(BLACK_SQUARE);
    service.icon.set(BLACK_SQUARE);

    int widthWith = rowOf(service).getPreferredSize().width;

    assertEquals(widthWithout + TreeIcons.SIZE + ElementTreeCellRenderer.ICON_GAP, widthWith);
  }

  @Test
  void rowWithoutIconIsAsItWas() {
    int widthBefore = rowOf(service).getPreferredSize().width;
    entity.icon.set(BLACK_SQUARE);

    rowOf(entity);

    assertEquals(widthBefore, rowOf(service).getPreferredSize().width);
  }

  /** An icon which can't be shown leaves the row as it is, it doesn't break the tree. */
  @Test
  void iconWhichCanNotBeShownIsLeftOut() {
    int widthBefore = rowOf(entity).getPreferredSize().width;
    entity.icon.set("this is no svg");

    assertEquals(widthBefore, rowOf(entity).getPreferredSize().width);
  }

  /** The icon is painted at the right end of the row, behind the text. */
  @Test
  void iconIsPaintedBehindTheName() {
    service.icon.set(BLACK_SQUARE);
    JComponent row = rowOf(service);
    Dimension size = row.getPreferredSize();
    row.setSize(size);
    BufferedImage image = new BufferedImage(size.width, size.height, BufferedImage.TYPE_INT_ARGB);
    row.paint(image.createGraphics());

    assertTrue(hasDarkPixelIn(image, size.width - TreeIcons.SIZE, size.width), "no icon at the end of the row");
  }

  private static boolean hasDarkPixelIn(BufferedImage image, int fromX, int toX) {
    for (int x = fromX; x < toX; x++) {
      for (int y = 0; y < image.getHeight(); y++) {
        Color color = new Color(image.getRGB(x, y), true);
        if (color.getAlpha() > 0 && color.getRed() < 80 && color.getGreen() < 80 && color.getBlue() < 80) {
          return true;
        }
      }
    }
    return false;
  }
}
