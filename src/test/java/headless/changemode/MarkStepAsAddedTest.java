package headless.changemode;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import specman.ChangeSet;
import specman.editarea.TextEditArea;
import specman.editarea.image.AbstractImageEditArea;
import specman.ops.MarkStepAsAddedADBLOp;
import specman.ops.buttons.AbstractCreateStepOpButton;
import specman.undo.manager.UndoRecording;
import specman.view.AbstractSchrittView;
import specman.view.EinfacherSchrittView;
import specman.visitor.StepCollector;
import specman.visitor.TextAreaCollector;

import java.awt.image.BufferedImage;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * A step can be made an addition of the current change set after the fact. Only the step itself is concerned: Its
 * texts, branch headings and the other areas, and its own coloring. The steps inside a structured step remain as
 * they are. A step which has already been added by another change set changes over to the current one.
 */
class MarkStepAsAddedTest extends AbstractChangemodeTest {

  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testSimpleStepBecomesAddedCompletely() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    enableChangeMode(TARGET);

    markAsAdded(step);

    assertColoredBy(step, TARGET);
    specman.undo();
    assertUncolored(step);
    specman.redo();
    assertColoredBy(step, TARGET);
  }

  @ParameterizedTest
  @MethodSource("headless.changemode.AbstractChangemodeTest#stepCreationButtons")
  void testStepsInsideAStructuredStepStayUntouched(Class<? extends AbstractCreateStepOpButton> buttonType) {
    specman.click(buttonType);
    AbstractSchrittView step = specman.findStepByStepID("1");
    enableChangeMode(TARGET);

    markAsAdded(step);

    assertTrue(step.getChangeInfo().isAdded(), "step must be added");
    assertEquals(TARGET, step.getChangeInfo().changeSet());
    assertOwnTextsAddedAndSubstepsUntouched(step);
    specman.undo();
    assertUncolored(step);
  }

  @Test
  void testStepAddedByAnotherChangeSetChangesOverToTheCurrentOne() {
    enableChangeMode(EARLIER);
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    assertColoredBy(step, EARLIER);
    specman.selectChangeSet(TARGET);

    markAsAdded(step);

    assertColoredBy(step, TARGET);
  }

  @Test
  void testDeletedPictureInTheStepIsRemoved() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.addImage(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB));
    AbstractImageEditArea picture = text.getParent().getEditAreaAt(1).asImageArea();
    enableChangeMode(EARLIER);
    try (UndoRecording ur = specman.composeUndo()) {
      picture.setGeloeschtMarkiertStilUDBL(EARLIER);
    }
    specman.selectChangeSet(TARGET);

    markAsAdded(step);

    assertNull(picture.getParent(), "deleted picture is removed");
    assertWholeTextMarkedAsChangedBy(text, TARGET);
  }

  private static void markAsAdded(AbstractSchrittView step) {
    new MarkStepAsAddedADBLOp(specman, step).run();
  }

  /** The texts of the step itself, including branch headings, are marked as changed, those in its substeps not. */
  private static void assertOwnTextsAddedAndSubstepsUntouched(AbstractSchrittView step) {
    Set<TextEditArea> substepTexts = substepsOf(step).stream()
      .flatMap(substep -> textsOf(substep).stream())
      .collect(Collectors.toSet());
    for (TextEditArea text : textsOf(step)) {
      if (substepTexts.contains(text)) {
        assertNoChangeMarkups(text);
        assertTrue(text.getChangeInfo().isUntracked(), "text in a substep must stay untracked");
      }
      else {
        assertWholeTextMarkedAsChangedBy(text, TARGET);
      }
    }
    for (AbstractSchrittView substep : substepsOf(step)) {
      assertTrue(substep.getChangeInfo().isUntracked(), "substep " + substep.getNumber() + " must stay untracked");
    }
  }

  private static List<AbstractSchrittView> substepsOf(AbstractSchrittView step) {
    StepCollector collector = new StepCollector();
    step.traverse(collector);
    return collector.steps().stream().filter(collected -> collected != step).toList();
  }

  private static List<TextEditArea> textsOf(AbstractSchrittView step) {
    TextAreaCollector collector = new TextAreaCollector();
    step.traverse(collector);
    return collector.textAreas();
  }
}
