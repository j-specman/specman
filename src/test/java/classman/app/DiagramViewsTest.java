package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The area of the open diagrams stays quiet while one diagram is open and gets tabs with the second one. */
class DiagramViewsTest {
  private static final String SOURCE = "classdiagram \"%s\" (%s) {\n    class Customer (04de91aa) at(20, 20)\n}";

  private ClassmanModel_LIMO model;
  private Diagram_LIMO overview;
  private Diagram_LIMO details;
  private DiagramViews views;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    overview = model.createDiagram(model.root(), "classdiagram", "Overview", SOURCE.formatted("Overview", "aaaaaaaa"));
    details = model.createDiagram(model.root(), "classdiagram", "Details", SOURCE.formatted("Details", "bbbbbbbb"));
    views = new DiagramViews();
    views.showModel(model);
  }

  /** One diagram has no tabs, the second one brings them, and closing it takes them away again. */
  @Test
  void tabsFromSecondDiagram() {
    views.open(overview);
    assertFalse(views.isShowingTabs());

    views.open(details);
    assertTrue(views.isShowingTabs());
    assertEquals(2, views.openCount());

    views.close(views.viewOf(details));
    assertFalse(views.isShowingTabs());
    assertEquals(1, views.openCount());
  }

  /** A diagram which is open already is shown, not opened a second time. */
  @Test
  void openTwice() {
    views.open(overview);
    views.open(overview);

    assertEquals(1, views.openCount());
  }

  /** A diagram which is deleted from the model is closed. */
  @Test
  void deletedDiagramCloses() {
    views.open(overview);
    views.open(details);

    model.remove(details);

    assertEquals(1, views.openCount());
    assertFalse(views.isShowingTabs());
  }

  /** The diagrams of the model which was shown before are not open any more. */
  @Test
  void anotherModelClosesAll() {
    views.open(overview);

    views.showModel(new ClassmanModel_LIMO("Other", new Random(4)));

    assertEquals(0, views.openCount());
  }
}
