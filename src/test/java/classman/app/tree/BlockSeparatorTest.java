package classman.app.tree;

import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.Visibility_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JComponent;
import javax.swing.JTree;
import javax.swing.UIManager;
import javax.swing.tree.DefaultMutableTreeNode;
import java.awt.FontMetrics;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The line between the blocks below a class: which rows have it, and how long it is. */
class BlockSeparatorTest {
  private static final int LINE_Y = 2;

  private ModelTreeModel tree;
  private JTree view;
  private DefaultMutableTreeNode kundeNode;
  private DefaultMutableTreeNode firstAttribute;
  private DefaultMutableTreeNode method;
  private DefaultMutableTreeNode relation;
  private DefaultMutableTreeNode onlyAttribute;

  /** Kunde has an attribute, a method and a relation, Konto only an attribute. */
  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Bank", new Random(3));
    Package_LIMO core = model.createPackage(model.root(), "Core");
    Classifier_LIMO kunde = model.createClassifier(core, ClassKind_V001.CLASS, "Kunde");
    Classifier_LIMO konto = model.createClassifier(core, ClassKind_V001.CLASS, "Konto");
    model.createAttribute(kunde, Visibility_V001.PRIVATE, "name", "String");
    model.createMethod(kunde, Visibility_V001.PUBLIC, "open", "Konto");
    model.createRelation(RelationType_V001.ASSOCIATION, kunde.id(), konto.id());
    model.createAttribute(konto, Visibility_V001.PRIVATE, "number", "int");
    tree = new ModelTreeModel(model);
    view = new ElementTree(false);
    view.setModel(tree);
    kundeNode = tree.treeNodeOf(kunde);
    firstAttribute = (DefaultMutableTreeNode) kundeNode.getChildAt(0);
    method = (DefaultMutableTreeNode) kundeNode.getChildAt(1);
    relation = (DefaultMutableTreeNode) kundeNode.getChildAt(2);
    onlyAttribute = (DefaultMutableTreeNode) tree.treeNodeOf(konto).getChildAt(0);
  }

  /** Only the first row of a block which has another block before it gets the line. */
  @Test
  void rowsWithLine() {
    assertFalse(ClassChildOrder.startsBlock(tree.getRoot()));
    assertFalse(ClassChildOrder.startsBlock(kundeNode));
    assertFalse(ClassChildOrder.startsBlock(firstAttribute));
    assertTrue(ClassChildOrder.startsBlock(method));
    assertTrue(ClassChildOrder.startsBlock(relation));
    assertFalse(ClassChildOrder.startsBlock(onlyAttribute));
  }

  /** The line is as long as the longest text below the class, here the relation, and the row is as wide as the line. */
  @Test
  void lineAsLongAsLongestRow() {
    BufferedImage picture = paintRow(method);
    FontMetrics metrics = view.getFontMetrics(view.getFont());
    int start = rendererOf(method).getInsets().left;
    int length = metrics.stringWidth(ElementTreeCellRenderer.textOf(relation));

    int lineColor = UIManager.getColor("Separator.foreground").getRGB();
    assertEquals(lineColor, picture.getRGB(start, LINE_Y));
    assertEquals(lineColor, picture.getRGB(start + length, LINE_Y));
    assertEquals(start + length + 1, picture.getWidth());
  }

  private BufferedImage paintRow(DefaultMutableTreeNode row) {
    JComponent renderer = rendererOf(row);
    renderer.setSize(renderer.getPreferredSize());
    BufferedImage picture = new BufferedImage(renderer.getWidth(), renderer.getHeight(), BufferedImage.TYPE_INT_ARGB);
    Graphics2D graphics = picture.createGraphics();
    renderer.paint(graphics);
    graphics.dispose();
    return picture;
  }

  private JComponent rendererOf(DefaultMutableTreeNode row) {
    return (JComponent) view.getCellRenderer().getTreeCellRendererComponent(view, row, false, false, true, 0, false);
  }
}
