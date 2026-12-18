package headless.changemode;

import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.view.EinfacherSchrittView;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.DELETE_ITEM;
import static specman.metatag.stepnumberlabel.StepnumberContextMenu.MARK_ADDED_ITEM;

/**
 * The step number's context menu offers marking a step as added in change mode, unless the current change set has
 * added the step already or the step is deleted.
 */
class MarkStepAsAddedMenuTest extends AbstractChangemodeTest {

  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testNotAvailableOutsideChangeMode() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();

    assertFalse(specman.contextMenuItem(step, MARK_ADDED_ITEM).isEnabled());
  }

  @Test
  void testMarksUntrackedStepAsAdded() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    enableChangeMode(TARGET);
    assertTrue(specman.contextMenuItem(step, MARK_ADDED_ITEM).isEnabled());

    specman.clickContextMenuItem(step, MARK_ADDED_ITEM);

    assertColoredBy(step, TARGET);
    assertFalse(specman.contextMenuItem(step, MARK_ADDED_ITEM).isEnabled(), "already added by the current change set");
    specman.undo();
    assertUncolored(step);
  }

  @Test
  void testNotAvailableForStepAddedByTheCurrentChangeSet() {
    enableChangeMode(TARGET);
    EinfacherSchrittView step = specman.clickNewSimpleStep();

    assertFalse(specman.contextMenuItem(step, MARK_ADDED_ITEM).isEnabled());
  }

  @Test
  void testChangesStepAddedByAnotherChangeSetOver() {
    enableChangeMode(EARLIER);
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    specman.selectChangeSet(TARGET);
    assertTrue(specman.contextMenuItem(step, MARK_ADDED_ITEM).isEnabled());

    specman.clickContextMenuItem(step, MARK_ADDED_ITEM);

    assertColoredBy(step, TARGET);
  }

  @Test
  void testNotAvailableForDeletedStep() {
    specman.clickNewSimpleStep();
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    enableChangeMode(TARGET);
    specman.clickContextMenuItem(step, DELETE_ITEM);
    assertTrue(step.getChangeInfo().isDeleted(), "step must be marked as deleted");

    assertFalse(specman.contextMenuItem(step, MARK_ADDED_ITEM).isEnabled());
  }
}
