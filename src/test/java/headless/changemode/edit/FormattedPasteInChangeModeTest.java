package headless.changemode.edit;

import headless.changemode.AbstractChangemodeTest;
import net.atlanticbb.tantlinger.ui.text.actions.CopyAction;
import net.atlanticbb.tantlinger.ui.text.actions.CutAction;
import net.atlanticbb.tantlinger.ui.text.actions.PasteAction;
import org.junit.jupiter.api.Test;
import specman.ChangeSet;
import specman.editarea.TextEditArea;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedElement;
import specman.editarea.document.WrappedPosition;
import specman.editarea.markups.MarkupSearchPurpose;
import specman.editarea.markups.MarkupType;
import specman.model.v002.Markup_V002;
import specman.model.v002.TextEditAreaModel_V002;
import specman.view.EinfacherSchrittView;

import javax.swing.Action;
import javax.swing.JMenu;
import javax.swing.JMenuBar;
import javax.swing.JMenuItem;
import javax.swing.text.AttributeSet;
import javax.swing.text.DefaultCaret;
import javax.swing.text.GlyphView;
import javax.swing.text.StyleConstants;
import javax.swing.text.View;
import javax.swing.text.html.CSS;
import java.awt.Color;
import java.awt.Component;
import java.awt.Graphics2D;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.List;

import static common.UiInputConventions.menuShortcutMask;
import static headless.HeadlessExtension.specman;
import static headless.SpecmanFT.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static specman.editarea.document.WrappedDocumentUtil.elementHatDurchgestrichenenText;

/**
 * Verifies that pasting formatted text while change tracking is enabled marks and visibly renders
 * the pasted text in the active change set — including HTML carrying nested
 * {@code <span style="background-color: ...">} wrappers, steplink boundaries, multi-paragraph pastes,
 * menu-triggered Cut/Copy/Paste, and Undo/Redo.
 */
class FormattedPasteInChangeModeTest extends AbstractChangemodeTest {

  private static final ChangeSet YELLOW = ChangeSet.ALL.get("yellow");
  private static final ChangeSet BLUE = ChangeSet.ALL.get("blue");

  @Test
  void testSingleParagraphPasteWithTransparentBackgroundSpanIsMarkedAndRendered() {
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    TextEditArea sourceText = source.getFirstEditArea().asTextArea();
    sourceText.setText("<b><span style=\"background-color: rgba(255, 255, 255, 0.0)\">"
        + "<font color=\"#000000\">Read vocabulary</font></span></b>");

    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea targetText = target.getFirstEditArea().asTextArea();
    targetText.selectAll();
    targetText.replaceSelection("Hello world");

    // Copy "vocabulary" (UI offsets 6..16)
    sourceText.select(6, 16);
    specman.focus(source);
    specman.press(KeyEvent.VK_C, menuShortcutMask());

    enableChangeMode(YELLOW);
    pasteAt(target, targetText, 7);

    assertEquals("Hello vocabularyworld", targetText.getPlainText());
    assertBoldRange(targetText, 6, 16, true);
    assertSingleChangedMarkup(targetText.findMarkups(MarkupSearchPurpose.All), 6, 15, YELLOW);
    TextEditAreaModel_V002 model = targetText.toModel(true);
    assertSingleChangedMarkup(model.markups, 6, 15, YELLOW);
    assertFalse(model.text.contains("background-color:"), "stale background-color span must be stripped: " + model.text);
    assertRenderedBackground(targetText, 7, 17, YELLOW.textColor());
  }

  @Test
  void testFormattedTextWithDifferentBackgroundSpanUsesActiveChangeSetOrNoMarkWhenOff() {
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    TextEditArea sourceText = source.getFirstEditArea().asTextArea();
    sourceText.setText("<i><span style=\"background-color: #ffff00\">styled</span></i>");

    sourceText.selectAll();
    specman.focus(source);
    specman.press(KeyEvent.VK_C, menuShortcutMask());

    // Paste with change mode ON (blue)
    EinfacherSchrittView targetBlue = specman.clickNewSimpleStep();
    TextEditArea textBlue = targetBlue.getFirstEditArea().asTextArea();
    textBlue.selectAll();
    textBlue.replaceSelection("AB");
    enableChangeMode(BLUE);
    pasteAt(targetBlue, textBlue, 2);

    assertEquals("AstyledB", textBlue.getPlainText());
    assertSingleChangedMarkup(textBlue.findMarkups(MarkupSearchPurpose.All), 1, 6, BLUE);
    assertRenderedBackground(textBlue, 2, 8, BLUE.textColor());

    // Paste with change mode OFF
    specman.toggleChangeMode();
    assertFalse(specman.aenderungenVerfolgen());
    EinfacherSchrittView targetOff = specman.clickNewSimpleStep();
    TextEditArea textOff = targetOff.getFirstEditArea().asTextArea();
    textOff.selectAll();
    textOff.replaceSelection("AB");
    pasteAt(targetOff, textOff, 2);

    assertEquals("AstyledB", textOff.getPlainText());
    assertNoChangeMarkups(textOff);
    assertRenderedBackgroundNot(textOff, 2, 8, YELLOW.textColor());
    assertRenderedBackgroundNot(textOff, 2, 8, BLUE.textColor());
  }

  @Test
  void testFormattedPasteRightBeforeUntrackedSteplinkIsMarkedAsChanged() {
    EinfacherSchrittView referenced = specman.clickNewSimpleStep();
    TextEditArea sourceText = referenced.getFirstEditArea().asTextArea();
    sourceText.setText("<b>step </b>");

    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea targetText = target.getFirstEditArea().asTextArea();
    targetText.selectAll();
    targetText.replaceSelection("See ");
    targetText.setCaretPosition(5);
    targetText.addStepnumberLink(referenced);

    sourceText.selectAll();
    specman.focus(referenced);
    specman.press(KeyEvent.VK_C, menuShortcutMask());

    enableChangeMode(YELLOW);
    pasteAt(target, targetText, 5); // right before the untracked Steplink "1"

    assertEquals("See step 1", targetText.getPlainText());
    List<Markup_V002> markups = targetText.findMarkups(MarkupSearchPurpose.All);
    assertEquals(2, markups.size(), "expected Changed span + Steplink span: " + markups);
    assertEquals(MarkupType.Changed, markups.get(0).type);
    assertEquals(YELLOW.name, markups.get(0).changeset);
    assertEquals(4, markups.get(0).from);
    assertEquals(8, markups.get(0).to);
    assertEquals(MarkupType.Steplink, markups.get(1).type);
    assertEquals(9, markups.get(1).from);
    assertEquals(9, markups.get(1).to);
    assertRenderedBackground(targetText, 5, 10, YELLOW.textColor());
  }

  @Test
  void testMultiParagraphFormattedPasteWithBackgroundSpanAndSteplink() {
    EinfacherSchrittView referenced = specman.clickNewSimpleStep();
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    TextEditArea sourceText = source.getFirstEditArea().asTextArea();
    sourceText.setText("<h1><span style=\"background-color: rgba(255, 255, 255, 0.0)\">Title</span></h1>"
        + "<div><span style=\"background-color: rgba(255, 255, 255, 0.0)\">See </span></div>");
    sourceText.setCaretPosition(sourceText.getDocument().getLength());
    sourceText.addStepnumberLink(referenced);
    sourceText.selectAll();
    specman.focus(source);
    specman.press(KeyEvent.VK_C, menuShortcutMask());

    // 1. Paste into the middle of an untracked step
    EinfacherSchrittView middleTarget = specman.clickNewSimpleStep();
    TextEditArea middleText = middleTarget.getFirstEditArea().asTextArea();
    middleText.selectAll();
    middleText.replaceSelection("Hello world");

    enableChangeMode(BLUE);
    pasteAt(middleTarget, middleText, 7);

    String middlePlain = middleText.getPlainText();
    assertTrue(middlePlain.startsWith("Hello "), middlePlain);
    assertTrue(middlePlain.contains("Title"), middlePlain);
    assertTrue(middlePlain.contains("See 1") || middlePlain.contains("See1"), middlePlain);
    assertTrue(middlePlain.endsWith("world"), middlePlain);
    assertFalse(middleText.getText().contains("background-color:"), middleText.getText());
    assertSteplinkAtExpectedChar(middleText, '1', MarkupType.ChangedSteplink, BLUE);
    assertSubstringMarkedAndRendered(middleText, "Title", BLUE);

    // 2. Paste into an empty untracked step
    specman.toggleChangeMode();
    EinfacherSchrittView emptyTarget = specman.clickNewSimpleStep();
    TextEditArea emptyText = emptyTarget.getFirstEditArea().asTextArea();
    emptyText.selectAll();
    emptyText.replaceSelection("");
    specman.toggleChangeMode();
    specman.selectChangeSet(YELLOW);

    pasteAt(emptyTarget, emptyText, 1);

    assertFalse(emptyText.getText().contains("background-color:"), emptyText.getText());
    assertSteplinkAtExpectedChar(emptyText, '1', MarkupType.ChangedSteplink, YELLOW);
    assertSubstringMarkedAndRendered(emptyText, "Title", YELLOW);
  }

  @Test
  void testEditMenuCopyCutPastePreservesFormattingAndMarksChanges() {
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    TextEditArea sourceText = source.getFirstEditArea().asTextArea();
    sourceText.setText("<b><span style=\"background-color: rgba(255, 255, 255, 0.0)\">formatted</span></b>");

    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea targetText = target.getFirstEditArea().asTextArea();
    targetText.selectAll();
    targetText.replaceSelection("Hello old");

    // Copy via Edit menu CopyAction
    sourceText.selectAll();
    specman.focus(source);
    triggerEditMenuAction(CopyAction.class);

    enableChangeMode(YELLOW);
    // Select "old" (UI offsets 7..10) and paste via Edit menu PasteAction
    targetText.select(7, 10);
    specman.focus(target);
    triggerEditMenuAction(PasteAction.class);

    assertEquals("Hello oldformatted", targetText.getPlainText());
    assertStruckThroughRange(targetText, 6, 9, true);
    assertStruckThroughRange(targetText, 9, 18, false);
    assertBoldRange(targetText, 9, 18, true);
    assertRenderedBackground(targetText, 10, 19, YELLOW.textColor());

    // Cut via Edit menu CutAction in change mode
    targetText.select(1, 6); // "Hello"
    specman.focus(target);
    triggerEditMenuAction(CutAction.class);
    assertStruckThroughRange(targetText, 0, 5, true);

    targetText.setCaretPosition(targetText.getDocument().getLength());
    triggerEditMenuAction(PasteAction.class);
    assertTrue(targetText.getPlainText().endsWith("Hello"), targetText.getPlainText());
    assertRenderedBackground(targetText,
        targetText.getDocument().getLength() - 5, targetText.getDocument().getLength(), YELLOW.textColor());
  }

  @Test
  void testUndoAndRedoOfFormattedPasteOverSelectionInChangeMode() {
    EinfacherSchrittView source = specman.clickNewSimpleStep();
    TextEditArea sourceText = source.getFirstEditArea().asTextArea();
    sourceText.setText("<b><span style=\"background-color: rgba(255, 255, 255, 0.0)\">new</span></b>");
    sourceText.selectAll();
    specman.focus(source);
    specman.press(KeyEvent.VK_C, menuShortcutMask());

    EinfacherSchrittView target = specman.clickNewSimpleStep();
    TextEditArea targetText = target.getFirstEditArea().asTextArea();
    targetText.selectAll();
    targetText.replaceSelection("Hello old");

    enableChangeMode(YELLOW);
    specman.layoutComponents();
    targetText.select(7, 10); // "old"
    ((DefaultCaret) targetText.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
    specman.focus(target);
    specman.press(KeyEvent.VK_V, menuShortcutMask());

    assertEquals("Hello oldnew", targetText.getPlainText());
    assertStruckThroughRange(targetText, 6, 9, true);
    assertRenderedBackground(targetText, 10, 13, YELLOW.textColor());

    specman.undo();
    assertEquals("Hello old", targetText.getPlainText());
    assertNoChangeMarkups(targetText);
    assertStruckThroughRange(targetText, 0, 9, false);

    specman.redo();
    assertEquals("Hello oldnew", targetText.getPlainText());
    assertStruckThroughRange(targetText, 6, 9, true);
    assertRenderedBackground(targetText, 10, 13, YELLOW.textColor());
  }

  private static void pasteAt(EinfacherSchrittView step, TextEditArea text, int caretOffset) {
    specman.layoutComponents();
    text.setCaretPosition(caretOffset);
    ((DefaultCaret) text.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
    specman.focus(step);
    specman.press(KeyEvent.VK_V, menuShortcutMask());
  }

  private static void triggerEditMenuAction(Class<? extends Action> actionType) {
    JMenuBar menuBar = specman.getJMenuBar();
    for (int i = 0; i < menuBar.getMenuCount(); i++) {
      JMenu menu = menuBar.getMenu(i);
      if (menu == null) {
        continue;
      }
      for (Component c : menu.getMenuComponents()) {
        if (c instanceof JMenuItem item && actionType.isInstance(item.getAction())) {
          item.doClick(0);
          return;
        }
      }
    }
    throw new AssertionError("No menu item found for action " + actionType.getSimpleName());
  }

  private static void assertSingleChangedMarkup(List<Markup_V002> markups, int from, int to, ChangeSet cs) {
    assertEquals(1, markups.size(), "expected a single Changed markup: " + markups);
    Markup_V002 m = markups.get(0);
    assertEquals(MarkupType.Changed, m.type);
    assertEquals(cs.name, m.changeset);
    assertEquals(from, m.from);
    assertEquals(to, m.to);
  }

  private static void assertBoldRange(TextEditArea text, int modelFrom, int modelToExclusive, boolean expected) {
    WrappedDocument doc = text.getWrappedDocument();
    for (int i = modelFrom; i < modelToExclusive; i++) {
      AttributeSet attrs = doc.getCharacterElement(doc.fromModel(i)).getAttributes();
      assertEquals(expected, StyleConstants.isBold(attrs),
          "bold at model index " + i + " of '" + text.getPlainText() + "'");
    }
  }

  private static void assertStruckThroughRange(TextEditArea text, int modelFrom, int modelToExclusive, boolean expected) {
    WrappedDocument doc = text.getWrappedDocument();
    for (int i = modelFrom; i < modelToExclusive; i++) {
      WrappedPosition p = doc.fromModel(i);
      WrappedElement el = doc.getCharacterElement(p);
      assertEquals(expected, elementHatDurchgestrichenenText(el),
          "strikethrough at model index " + i + " of '" + text.getPlainText() + "'");
    }
  }

  private static void assertSteplinkAtExpectedChar(TextEditArea text, char linkChar, MarkupType expectedType, ChangeSet cs) {
    String plain = text.getPlainText();
    int idx = plain.indexOf(linkChar);
    assertTrue(idx >= 0, "steplink char '" + linkChar + "' missing in '" + plain + "'");
    List<Markup_V002> markups = text.findMarkups(MarkupSearchPurpose.All);
    Markup_V002 linkMarkup = markups.stream()
        .filter(m -> m.from <= idx && idx <= m.to)
        .findFirst()
        .orElseThrow(() -> new AssertionError("No markup covering steplink at " + idx + ": " + markups));
    assertEquals(expectedType, linkMarkup.type);
    assertEquals(cs.name, linkMarkup.changeset);
    assertRenderedBackground(text, idx + 1, idx + 2, cs.stepnumberLinkColor());
  }

  private static void assertSubstringMarkedAndRendered(TextEditArea text, String substring, ChangeSet cs) {
    int modelStart = text.getPlainText().indexOf(substring);
    assertTrue(modelStart >= 0, "'" + substring + "' missing in '" + text.getPlainText() + "'");
    int uiStart = modelStart + 1;
    assertRenderedBackground(text, uiStart, uiStart + substring.length(), cs.textColor());
  }

  private static void paintForViewInspection(TextEditArea text) {
    onEdt(() -> {
      text.setSize(400, 200);
      BufferedImage img = new BufferedImage(400, 200, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = img.createGraphics();
      text.paint(g);
      g.dispose();
    });
  }

  private static void assertRenderedBackground(TextEditArea text, int uiFrom, int uiToExclusive, Color expected) {
    paintForViewInspection(text);
    View root = text.getUI().getRootView(text);
    for (int offset = uiFrom; offset < uiToExclusive; offset++) {
      Color actual = findGlyphBackgroundAt(root, offset);
      assertEquals(expected, actual, "rendered GlyphView background at UI offset " + offset
          + " (cssBg=" + findGlyphCssBgAt(root, offset) + ") in '" + text.getPlainText() + "'");
    }
  }

  private static void assertRenderedBackgroundNot(TextEditArea text, int uiFrom, int uiToExclusive, Color unexpected) {
    paintForViewInspection(text);
    View root = text.getUI().getRootView(text);
    for (int offset = uiFrom; offset < uiToExclusive; offset++) {
      assertNotEquals(unexpected, findGlyphBackgroundAt(root, offset),
          "rendered GlyphView background at UI offset " + offset + " must not be " + unexpected);
    }
  }

  private static Color findGlyphBackgroundAt(View view, int offset) {
    if (view instanceof GlyphView glyph && view.getStartOffset() <= offset && offset < view.getEndOffset()) {
      return glyph.getBackground();
    }
    for (int i = 0; i < view.getViewCount(); i++) {
      Color found = findGlyphBackgroundAt(view.getView(i), offset);
      if (found != null) {
        return found;
      }
    }
    return null;
  }

  private static Object findGlyphCssBgAt(View view, int offset) {
    if (view instanceof GlyphView && view.getStartOffset() <= offset && offset < view.getEndOffset()) {
      AttributeSet attrs = view.getAttributes();
      return attrs != null ? attrs.getAttribute(CSS.Attribute.BACKGROUND_COLOR) : null;
    }
    for (int i = 0; i < view.getViewCount(); i++) {
      Object found = findGlyphCssBgAt(view.getView(i), offset);
      if (found != null) {
        return found;
      }
    }
    return null;
  }
}
