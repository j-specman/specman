package classman.app;

import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The ribbon bar accepts or rejects the marks of the chosen change set in all diagrams at once. */
class ChangeModeActionsTest {
  private static final String MARKED = "classdiagram {\n  class A (11111111) change(added, yellow) at(10, 60)\n"
    + "  class B (22222222) change(added, pink) at(200, 60)\n}";

  private ClassmanModel_LIMO model;
  private Diagram_LIMO first;
  private Diagram_LIMO second;
  private ChangeModeActions actions;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    first = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "One", MARKED);
    second = model.createDiagram(model.root(), ClassDiagramKind.KEYWORD, "Two", MARKED);
    actions = new ChangeModeActions(() -> model);
  }

  /** Only the marks of the chosen change set go, in every diagram, and one undo brings them all back. */
  @Test
  void acceptsOneChangeSetEverywhereInOneStep() {
    actions.accept();

    for (Diagram_LIMO diagram : model.diagrams()) {
      assertFalse(diagram.source.get().contains("change(added, yellow)"));
      assertTrue(diagram.source.get().contains("change(added, pink)"));
    }
    model.undo();
    assertTrue(first.source.get().contains("change(added, yellow)"));
    assertTrue(second.source.get().contains("change(added, yellow)"));
  }

  /** Merging gives the marks of the other change set to the chosen one, in every diagram. */
  @Test
  void mergesIntoChosenChangeSet() {
    actions.choose("pink");

    actions.merge("yellow");

    for (Diagram_LIMO diagram : model.diagrams()) {
      assertFalse(diagram.source.get().contains("yellow"));
      assertTrue(diagram.source.get().contains("change(added, pink)"));
    }
  }

  /** Rejecting an added class takes it out of the diagram. */
  @Test
  void rejectsWhatWasAdded() {
    actions.choose("pink");

    actions.reject();

    assertFalse(first.source.get().contains("class B"));
    assertTrue(first.source.get().contains("class A"));
  }
}
