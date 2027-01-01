package classman.app;

import classman.app.tree.ElementTree;
import classman.app.tree.ModelTreeModel;
import classman.model.live.AbstractElement_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JTree;
import javax.swing.tree.DefaultMutableTreeNode;
import javax.swing.tree.TreePath;
import java.util.List;
import java.util.Random;
import java.util.stream.IntStream;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;

/** The context menu of the model tree offers new things only for a package, in a package entry and two submenus with the
 * icons of what they make. */
class ModelTreePopupMenuTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private ClassmanModel_LIMO model;
  private JTree tree;
  private ModelTreeModel treeModel;
  private ModelTreePopupMenu popup;
  private Package_LIMO core;
  private Classifier_LIMO customer;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    core = model.createPackage(model.root(), "Core");
    customer = model.createClassifier(core, ClassKind_V001.CLASS, "Customer");
    treeModel = new ModelTreeModel(model);
    tree = new ElementTree(true);
    tree.setModel(treeModel);
    ModelTreeActions actions = new ModelTreeActions(tree, treeModel, model, warning -> true);
    popup = new ModelTreePopupMenu(tree, actions, new ShowInDiagramMenu(new WhereUsed(model), (diagram, element) -> { }), diagram -> { });
  }

  private JMenuItem entry(int index) {
    return (JMenuItem) popup.getComponent(index);
  }

  private List<String> entryTexts() {
    return java.util.Arrays.stream(popup.getComponents()).filter(JMenuItem.class::isInstance)
      .map(component -> ((JMenuItem) component).getText()).toList();
  }

  private static List<String> texts(JMenu menu) {
    return IntStream.range(0, menu.getItemCount()).mapToObj(i -> menu.getItem(i).getText()).toList();
  }

  private void select(AbstractElement_LIMO element) {
    DefaultMutableTreeNode node = treeModel.treeNodeOf(element);
    tree.setSelectionPath(new TreePath(node.getPath()));
    popup.showSelectionState();
  }

  /** Package, elements and diagrams are the first three entries, the last two are submenus. */
  @Test
  void newEntries() {
    assertEquals("New package", entry(0).getText());
    assertEquals("New element", entry(1).getText());
    assertEquals("New diagram", entry(2).getText());
    assertEquals(List.of("Class", "Interface", "Enum"), texts((JMenu) entry(1)));
    assertEquals(List.of("Class diagram", "Sequence diagram", "Sketch diagram"), texts((JMenu) entry(2)));
  }

  /** Every entry which makes something has the icon of what it makes. */
  @Test
  void entriesHaveIcons() {
    assertNotNull(entry(0).getIcon());
    for (int menuIndex = 1; menuIndex <= 2; menuIndex++) {
      JMenu menu = (JMenu) entry(menuIndex);
      for (int i = 0; i < menu.getItemCount(); i++) {
        assertNotNull(menu.getItem(i).getIcon(), menu.getItem(i).getText());
      }
    }
  }

  /** A package can have something new in it, the model itself too. */
  @Test
  void enabledForPackage() {
    select(core);
    assertTrue(entry(0).isEnabled() && entry(1).isEnabled() && entry(2).isEnabled());

    select(model.root());
    assertTrue(entry(0).isEnabled() && entry(1).isEnabled() && entry(2).isEnabled());
  }

  /** Next to a class something new would be its sister and look like part of it, so the menu doesn't offer anything new,
   * not even disabled: that would look as if it were possible. */
  @Test
  void noNewEntriesForClass() {
    select(customer);

    assertTrue(entryTexts().stream().noneMatch(text -> text.startsWith("New")), entryTexts().toString());
  }

  /** The menu of a diagram has "Open" as its first entry, in bold, and it shows the diagram. Any other node has no such entry. */
  @Test
  void diagramMenuOpens() {
    java.util.List<Diagram_LIMO> opened = new java.util.ArrayList<>();
    Diagram_LIMO overview = model.createDiagram(core, CLASS_KIND, "Overview", "classdiagram {\n}");
    treeModel = new ModelTreeModel(model);
    tree.setModel(treeModel);
    ModelTreeActions actions = new ModelTreeActions(tree, treeModel, model, warning -> true);
    popup = new ModelTreePopupMenu(tree, actions, new ShowInDiagramMenu(new WhereUsed(model), (diagram, element) -> { }), opened::add);

    select(overview);
    assertEquals("Open", entry(0).getText());
    assertTrue(entry(0).getFont().isBold());
    assertTrue(entryTexts().stream().noneMatch(text -> text.startsWith("New")), entryTexts().toString());
    entry(0).doClick();
    assertEquals(java.util.List.of(overview), opened);
  }
}
