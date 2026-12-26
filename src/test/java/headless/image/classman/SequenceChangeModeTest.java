package headless.image.classman;

import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.ops.buttons.MergeChangeSetsADBLOpButton;

import java.util.List;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static specman.DiagramToolBar.ACCEPT_CHANGES_BUTTON;
import static specman.DiagramToolBar.REJECT_CHANGES_BUTTON;

/** The change marks in the source of a sequence diagram, change(...) and was(...), are resolved when the changes of a
 * change set are accepted or rejected, and renamed when change sets are merged, like those of a class diagram. */
class SequenceChangeModeTest extends AbstractClassmanTest {

  private static final ChangeSet BLUE = ChangeSet.ALL.get("blue");
  private static final ChangeSet PINK = ChangeSet.ALL.get("pink");

  private static final String MARKED = """
      sequencediagram {
          lifeline A was(blue, Alpha) (aaaaaaaa)
          lifeline B (bbbbbbbb) change(added, blue)
          lifeline C (cccccccc) change(removed, blue)
          message (11111111) aaaaaaaa -> bbbbbbbb "to B"
          message (22222222) bbbbbbbb -> cccccccc "to C"
          message (33333333) aaaaaaaa -> bbbbbbbb "new" was(blue, old)
      }
      """;

  private static void startChangeMode(ChangeSet changeSet) {
    specman.toggleChangeMode();
    specman.selectChangeSet(changeSet);
  }

  private static SequenceDiagramModel_V001 model(ClassmanImageEditArea diagram) throws SequenceDiagramParseException {
    return new SequenceDiagramParser_V001().parse(diagram.getSource());
  }

  /** Scenario: Accepting resolves the marks of the current change set: added things stay, removed things go with the
   * messages which hang on them, changed texts keep their new text. */
  @Test
  void testAcceptingResolvesTheMarks() throws SequenceDiagramParseException {
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), MARKED);
    startChangeMode(BLUE);

    specman.click(ACCEPT_CHANGES_BUTTON);

    SequenceDiagramModel_V001 accepted = model(diagram);
    assertEquals(List.of("A", "B"), accepted.lifelines().stream().map(lifeline -> lifeline.name).toList());
    assertEquals(List.of("11111111", "33333333"), accepted.messages().stream().map(message -> message.id).toList());
    assertNull(accepted.messages().get(1).textChange);
    assertFalse(diagram.getSource().contains("blue"), diagram.getSource());
  }

  /** Scenario: Rejecting resolves the marks the other way: added things go with their messages, removed things stay,
   * changed texts get their old text back. */
  @Test
  void testRejectingBringsTheStateFromBeforeBack() throws SequenceDiagramParseException {
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), MARKED);
    startChangeMode(BLUE);

    specman.click(REJECT_CHANGES_BUTTON);

    SequenceDiagramModel_V001 rejected = model(diagram);
    assertEquals(List.of("Alpha", "C"), rejected.lifelines().stream().map(lifeline -> lifeline.name).toList());
    assertEquals(0, rejected.messages().size());
  }

  /** Scenario: A diagram without marks of the current change set keeps its source as it is, including its formatting. */
  @Test
  void testAcceptingWithoutMarksKeepsTheSource() {
    String plain = "sequencediagram   {\n  lifeline A (aaaaaaaa)\n}\n";
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), plain);
    startChangeMode(BLUE);

    specman.click(ACCEPT_CHANGES_BUTTON);

    assertEquals(plain, diagram.getSource());
  }

  /** Scenario: Accepting is a single undo step. Undo brings the marks back, redo resolves them again. */
  @Test
  void testUndoBringsTheMarksBack() {
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), MARKED);
    startChangeMode(BLUE);
    specman.click(ACCEPT_CHANGES_BUTTON);
    String accepted = diagram.getSource();

    specman.undo();

    assertEquals(MARKED, diagram.getSource());

    specman.redo();

    assertEquals(accepted, diagram.getSource());
  }

  /** Scenario: Merging a change set into the current one gives its marks the name of the current change set. */
  @Test
  void testMergingRenamesTheMarks() throws SequenceDiagramParseException {
    ClassmanImageEditArea diagram = diagramWithSource(containerOfNewStep(), MARKED);
    specman.toggleChangeMode();
    specman.selectChangeSet(PINK);

    specman.findComponent(MergeChangeSetsADBLOpButton.class).mergeChangeSets(BLUE);

    SequenceDiagramModel_V001 merged = model(diagram);
    assertEquals("pink", merged.lifelines().get(0).nameChange.changeSet);
    assertEquals("pink", merged.lifelines().get(1).change.changeSet);
    assertEquals("pink", merged.messages().get(2).textChange.changeSet);
    assertFalse(diagram.getSource().contains("blue"), diagram.getSource());
  }
}
