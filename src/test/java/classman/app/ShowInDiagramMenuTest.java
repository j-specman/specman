package classman.app;

import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.kind.ClassDiagramKind;
import classman.app.tree.TreeIcons;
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
import java.util.ArrayList;
import java.util.List;
import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The entry of the context menu which leads from an element to the diagrams where it appears. */
class ShowInDiagramMenuTest {
  private static final String ORDERS = "classdiagram {\n  class Order (22222222) at(10, 10)\n}";
  private static final String BOTH = "classdiagram {\n  class Customer (11111111) at(10, 10)\n"
    + "  class Order (22222222) at(200, 10)\n}";

  private ClassmanModel_LIMO model;
  private Package_LIMO core;
  private Classifier_LIMO customer;
  private Classifier_LIMO order;
  private Diagram_LIMO overview;
  private Diagram_LIMO orders;
  private final List<String> shown = new ArrayList<>();
  private ShowInDiagramMenu menu;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Shop", new Random(7));
    core = model.createPackage(model.root(), "Core");
    customer = model.createClassifier(core, "11111111", ClassKind_V001.CLASS, "Customer");
    order = model.createClassifier(core, "22222222", ClassKind_V001.CLASS, "Order");
    overview = model.createDiagram(model.root(), "dddddd01", ClassDiagramKind.KEYWORD, "Overview", BOTH);
    orders = model.createDiagram(model.root(), "dddddd02", ClassDiagramKind.KEYWORD, "Orders", ORDERS);
    menu = new ShowInDiagramMenu(new WhereUsed(model),
      (diagram, element) -> shown.add(diagram.name.get() + ":" + element.id()));
  }

  /** One diagram is a plain entry with its name, which shows the element there. */
  @Test
  void oneDiagramIsAPlainEntry() {
    JMenuItem entry = menu.entryFor(customer);

    assertEquals(AppTexts.showInDiagram("Overview"), entry.getText());
    entry.doClick();
    assertEquals(List.of("Overview:11111111"), shown);
  }

  /** Several diagrams are a menu of them, and the one which is chosen shows the element. */
  @Test
  void severalDiagramsAreAMenu() {
    JMenuItem entry = menu.entryFor(order);

    assertTrue(entry instanceof JMenu);
    JMenu submenu = (JMenu) entry;
    assertEquals(AppTexts.SHOW_IN_DIAGRAM, submenu.getText());
    assertEquals("Overview", submenu.getItem(0).getText());
    assertEquals("Orders", submenu.getItem(1).getText());
    submenu.getItem(1).doClick();
    assertEquals(List.of("Orders:22222222"), shown);
  }

  /** Each diagram has the icon of its kind in front of its name, in the entry of one diagram as in the menu. */
  @Test
  void iconOfTheKindOfDiagram() {
    Classifier_LIMO invoice = model.createClassifier(core, "33333333", ClassKind_V001.CLASS, "Invoice");
    model.createDiagram(model.root(), "dddddd03", SequenceDiagramKind.KEYWORD, "Flow",
      "sequencediagram {\n  lifeline A (aaaaaaaa) at(40) : A type(33333333)\n}");
    model.createDiagram(model.root(), "dddddd04", ClassDiagramKind.KEYWORD, "Invoices",
      "classdiagram {\n  class Invoice (33333333) at(10, 10)\n}");

    JMenu several = (JMenu) menu.entryFor(invoice);
    JMenuItem one = menu.entryFor(customer);

    assertSame(TreeIcons.diagramOfKind(SequenceDiagramKind.KEYWORD), several.getItem(0).getIcon());
    assertSame(TreeIcons.diagramOfKind(ClassDiagramKind.KEYWORD), several.getItem(1).getIcon());
    assertSame(TreeIcons.diagramOfKind(ClassDiagramKind.KEYWORD), one.getIcon());
  }

  /** An element which no diagram shows, a package, and what is no element of the model have a disabled entry. */
  @Test
  void disabledWithoutDiagram() {
    Classifier_LIMO fresh = model.createClassifier(core, ClassKind_V001.CLASS, "Fresh");

    assertFalse(menu.entryFor(fresh).isEnabled());
    assertFalse(menu.entryFor(core).isEnabled());
    assertFalse(menu.entryFor("not an element").isEnabled());
    assertFalse(menu.entryFor(null).isEnabled());
    assertEquals(AppTexts.SHOW_IN_DIAGRAM, menu.entryFor(core).getText());
    assertTrue(menu.entryFor(customer).isEnabled());
  }
}
