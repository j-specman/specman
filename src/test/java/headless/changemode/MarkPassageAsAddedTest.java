package headless.changemode;

import net.atlanticbb.tantlinger.ui.text.actions.StepnumberLinkPanel;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.editarea.TextEditArea;
import specman.editarea.markups.MarkupType;
import specman.editarea.markups.TextPassage;
import specman.model.v002.Markup_V002;
import specman.ops.buttons.CreateWhileStepOpButton;
import specman.undo.manager.UndoRecording;
import specman.view.EinfacherSchrittView;
import specman.view.WhileSchrittView;

import java.util.List;

import static headless.HeadlessExtension.specman;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.editarea.markups.MarkupSearchPurpose.All;

/**
 * A passage of a text can be made an addition of a change set after the fact. It is handled like a whole text, but
 * everything outside of the passage stays as it is, and so does the change info of the text area.
 */
class MarkPassageAsAddedTest extends AbstractChangemodeTest {

  private static final ChangeSet EARLIER = ChangeSet.ALL.get("pink");
  private static final ChangeSet TARGET = ChangeSet.ALL.get("blue");

  @Test
  void testOriginalPassageIsMarkedAlone() {
    TextEditArea text = textOf(specman.clickNewSimpleStep(), "abc def ghi");
    enableChangeMode(TARGET);

    markAsAdded(text, 4, 7);

    assertEquals("abc def ghi", text.getPlainText());
    assertMarkups(text, "4..6 Changed blue");
    assertTrue(text.getChangeInfo().isUntracked(), "text is not added as a whole");
  }

  @Test
  void testEarlierChangeIsSplitAtPassage() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = textOf(step, "abc def");
    enableChangeMode(EARLIER);
    addAtEnd(step, text, "XYZ");
    specman.selectChangeSet(TARGET);

    markAsAdded(text, 8, 9);

    assertEquals("abc defXYZ", text.getPlainText());
    assertMarkups(text, "7..7 Changed pink", "8..8 Changed blue", "9..9 Changed pink");
  }

  @Test
  void testDeletionInsidePassageIsRemovedAndOutsideStays() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = textOf(step, "abc def");
    enableChangeMode(EARLIER);
    deleteSelected(step, text, 5, 8);
    specman.selectChangeSet(TARGET);

    markAsAdded(text, 2, 5);

    assertEquals("abc ef", text.getPlainText());
    assertMarkups(text, "2..3 Changed blue", "4..5 Changed pink");
    assertFalse(isStruckThrough(text, 3), "the added space is not struck through");
    assertTrue(isStruckThrough(text, 4), "the remaining deletion stays struck through");
  }

  @Test
  void testUndoRestoresDeletionAndEarlierChanges() {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea text = textOf(step, "abc def");
    enableChangeMode(EARLIER);
    deleteSelected(step, text, 5, 8);
    specman.selectChangeSet(TARGET);
    markAsAdded(text, 2, 5);

    specman.undo();

    assertEquals("abc def", text.getPlainText());
    assertTrue(isStruckThrough(text, 4), "'d' struck through again");
    assertMarkups(text, "4..6 Changed pink");
  }

  @Test
  void testStepnumberLinkIsAddedCompletelyWhenCoveredPartly() {
    specman.click(CreateWhileStepOpButton.class);
    WhileSchrittView whileStep = specman.findStepByStepID("1", WhileSchrittView.class);
    EinfacherSchrittView substep = specman.findSubstep(whileStep, "1.1", EinfacherSchrittView.class);
    EinfacherSchrittView step2 = specman.clickNewSimpleStep();
    TextEditArea text = textOf(step2, "see ");
    specman.focus(step2);
    text.setCaretPosition(text.getDocument().getLength());
    StepnumberLinkPanel panel = specman.doEditStepnumberLink();
    specman.choose(panel, substep);
    Markup_V002 link = singleStepnumberLink(text);
    assertTrue(link.to > link.from, "the link has more than one character: " + link);
    enableChangeMode(TARGET);

    markAsAdded(text, link.from - 1, link.from + 1);

    assertMarkups(text, "3..3 Changed blue", link.from + ".." + link.to + " ChangedSteplink blue");
  }

  private static TextEditArea textOf(EinfacherSchrittView step, String content) {
    TextEditArea text = step.getFirstEditArea().asTextArea();
    text.selectAll();
    text.replaceSelection(content);
    return text;
  }

  /** Marks the characters from the first offset up to, but not including, the second one. */
  private static void markAsAdded(TextEditArea text, int from, int to) {
    try (UndoRecording ur = specman.composeUndo()) {
      text.markAsAddedUDBL(new TextPassage(from, to), TARGET);
    }
  }

  /** Each expected markup reads: from..to type change set. */
  private static void assertMarkups(TextEditArea text, String... expected) {
    List<String> actual = text.findMarkups(All).stream()
      .map(markup -> markup.from + ".." + markup.to + " " + markup.type + " " + markup.changeset)
      .toList();
    assertEquals(List.of(expected), actual);
  }

  private static Markup_V002 singleStepnumberLink(TextEditArea text) {
    List<Markup_V002> links = text.findMarkups(All).stream().filter(markup -> markup.type == MarkupType.Steplink).toList();
    assertEquals(1, links.size(), "step number links: " + links);
    return links.get(0);
  }
}
