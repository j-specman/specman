package headless.text;

import org.junit.jupiter.api.Test;
import specman.editarea.TextEditArea;
import specman.editarea.document.WrappedDocument;
import specman.editarea.keylistener.CopyKeyPressedHandler;
import specman.editarea.keylistener.PasteKeyPressedHandler;
import specman.view.EinfacherSchrittView;

import javax.swing.text.AttributeSet;
import javax.swing.text.DefaultCaret;
import javax.swing.text.GlyphView;
import javax.swing.text.StyleConstants;
import javax.swing.text.View;
import javax.swing.text.html.HTML;
import java.awt.Graphics2D;
import java.awt.image.BufferedImage;

import static headless.HeadlessExtension.specman;
import static headless.SpecmanFT.onEdt;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * Regression tests for formatted (especially italic) copy/paste, including {@code <pre>} blocks
 * followed by another block element and whitespace normalization during HTML round-trips.
 */
class FormattedCopyPasteTest extends AbstractTextTest {

  private static final String ANAGRAMMS_STEP_1_2_2_HTML = """
      <div>
        <span style="background-color: rgba(255, 255, 255, 0.0)"><font color="#000000" size="3"><i>Example:\s
        The line </i></font></span>
      </div>
      <pre><span style="background-color: rgba(255, 255, 255, 0.0)"><font color="#000000" size="3"><i>Peter Paul    Mary </i></font></span></pre>
      <div>
        <span style="background-color: rgba(255, 255, 255, 0.0)"><font color="#000000" size="3"><i>contributes\s
        the words &#8222;Peter&#8220;, &#8222;Paul&#8220;, and &#8222;Mary&#8220; to the vocabulary. There is no\s
        check for special characters within the words required.</i></font></span>
      </div>""";

  @Test
  void copyPasteFromPreInAnagrammsStepKeepsLastCharItalic() {
    TextEditArea source = newStepWithHtml(ANAGRAMMS_STEP_1_2_2_HTML);
    copySubstring(source, "Peter Paul    Mary");

    TextEditArea target = newStepWithPlainText("AB");
    pasteAt(target, 2);

    assertEquals("APeter Paul    MaryB", target.getPlainText());
    assertItalic(target, 0, 1, false);
    assertItalic(target, 1, 19, true);
    assertItalic(target, 19, 20, false);
    assertRenderedFontFamilyNot(target, 1, 2, "Monospaced");
    assertRenderedFontFamily(target, 2, 20, "Monospaced");
    assertRenderedFontFamilyNot(target, 20, 21, "Monospaced");
  }

  @Test
  void reCopyingPastedPhraseWithMultipleSpacesFromNormalParagraphKeepsAllCharsItalic() {
    TextEditArea source = newStepWithHtml(ANAGRAMMS_STEP_1_2_2_HTML);
    copySubstring(source, "Peter Paul    Mary");

    TextEditArea middle = newStepWithPlainText("AB");
    pasteAt(middle, 2);
    assertEquals("APeter Paul    MaryB", middle.getPlainText());

    copySubstring(middle, "Peter Paul    Mary");
    TextEditArea target = newStepWithPlainText("XY");
    pasteAt(target, 2);

    assertEquals("XPeter Paul    MaryY", target.getPlainText());
    assertItalic(target, 0, 1, false);
    assertItalic(target, 1, 19, true);
    assertItalic(target, 19, 20, false);
    assertRenderedFontFamily(target, 2, 20, "Monospaced");
  }

  @Test
  void copyPasteFromPreIntoPreDoesNotAddRedundantFaceAttribute() {
    TextEditArea source = newStepWithHtml(ANAGRAMMS_STEP_1_2_2_HTML);
    copySubstring(source, "Peter Paul    Mary");

    TextEditArea target = newStepWithHtml("<pre><i>prefix </i></pre>");
    pasteAt(target, target.getDocument().getLength());

    assertEquals("prefix Peter Paul    Mary", target.getPlainText());
    assertItalic(target, 7, 25, true);
    assertRenderedFontFamily(target, 8, 26, "Monospaced");
    assertFalse(target.getText().contains("face=\"Monospaced\""), target.getText());
  }

  @Test
  void copyPasteFromPreRespectsExplicitFontFamily() {
    TextEditArea source = newStepWithHtml("<pre><font face=\"SansSerif\"><i>explicit</i></font></pre>");
    copySubstring(source, "explicit");

    TextEditArea target = newStepWithPlainText("AB");
    pasteAt(target, 2);

    assertEquals("AexplicitB", target.getPlainText());
    assertItalic(target, 1, 9, true);
    assertRenderedFontFamily(target, 2, 10, "SansSerif");
  }

  @Test
  void copyPasteFromPreWithTrailingSpaceAndSingleCharPreserveItalic() {
    TextEditArea source = newStepWithHtml(ANAGRAMMS_STEP_1_2_2_HTML);

    copySubstring(source, "Peter Paul    Mary ");
    TextEditArea targetWithSpace = newStepWithPlainText("AB");
    pasteAt(targetWithSpace, 2);
    assertEquals("APeter Paul    Mary B", targetWithSpace.getPlainText());
    assertItalic(targetWithSpace, 1, 20, true);

    copySubstring(source, "M");
    TextEditArea targetSingleChar = newStepWithPlainText("AB");
    pasteAt(targetSingleChar, 2);
    assertEquals("AMB", targetSingleChar.getPlainText());
    assertItalic(targetSingleChar, 0, 1, false);
    assertItalic(targetSingleChar, 1, 2, true);
    assertItalic(targetSingleChar, 2, 3, false);
  }

  @Test
  void multiParagraphCopyEndingInPreFollowedByDivPreservesLastCharAndItalic() {
    TextEditArea source = newStepWithHtml(
        "<div><i>Line1</i></div><pre><i>Peter Paul    Mary </i></pre><div><i>next</i></div>");
    copySubstring(source, "Line1\nPeter Paul    Mary");

    TextEditArea target = newStepWithPlainText("AB");
    pasteAt(target, 2);

    String plain = target.getPlainText();
    int maryIdx = plain.indexOf("Peter Paul    Mary");
    assertTrue(maryIdx >= 0, "expected 'Peter Paul    Mary' in '" + plain.replace("\n", "\\n") + "'");
    assertItalic(target, maryIdx, maryIdx + "Peter Paul    Mary".length(), true);
  }

  @Test
  void normalPreEndingWithNewlineRoundTripsWithoutExtraNewlinesOrLostChars() {
    String html = "<pre><i>Peter Paul    Mary</i></pre><div><i>next</i></div>";
    TextEditArea original = newStepWithHtml(html);
    String expectedPlain = original.getPlainText();

    String serialized = original.getText();
    TextEditArea reloaded = newStepWithHtml(serialized);

    assertEquals(expectedPlain, reloaded.getPlainText());
    assertEquals(serialized, reloaded.getText());
    assertFalse(reloaded.getPlainText().contains("\n\n"));
  }

  @Test
  void leadingSpaceBeforeItalicKeepsSpaceNonItalicAndAllItalicCharsItalic() {
    TextEditArea source = newStepWithHtml("<div>foo <i>kursiv</i> bar</div>");
    copySubstring(source, " kursiv");

    TextEditArea target = newStepWithPlainText("AB");
    pasteAt(target, 2);

    assertEquals("A kursivB", target.getPlainText());
    assertItalic(target, 0, 2, false);
    assertItalic(target, 2, 8, true);
    assertItalic(target, 8, 9, false);
  }

  @Test
  void multipleSpacesTypedInsideItalicInNormalParagraphKeepAllCharsItalic() {
    TextEditArea source = newStepWithHtml("<i>ab</i>");
    source.setCaretPosition(2);
    source.replaceSelection("   ");
    assertEquals("a   b", source.getPlainText());

    copySubstring(source, "a   b");
    TextEditArea target = newStepWithPlainText("XY");
    pasteAt(target, 2);

    assertEquals("Xa   bY", target.getPlainText());
    assertItalic(target, 0, 1, false);
    assertItalic(target, 1, 6, true);
    assertItalic(target, 6, 7, false);
  }

  private static TextEditArea newStepWithHtml(String html) {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea area = textAreaOf(step);
    area.setText(html);
    return area;
  }

  private static TextEditArea newStepWithPlainText(String text) {
    EinfacherSchrittView step = specman.clickNewSimpleStep();
    TextEditArea area = textAreaOf(step);
    area.selectAll();
    area.replaceSelection(text);
    return area;
  }

  private static void copySubstring(TextEditArea source, String substring) {
    String plain = source.getPlainText();
    int idx = plain.indexOf(substring);
    assertTrue(idx >= 0, "'" + substring + "' not found in '" + plain.replace("\n", "\\n") + "'");
    source.select(idx + 1, idx + 1 + substring.length());
    new CopyKeyPressedHandler(source).handle();
  }

  private static void pasteAt(TextEditArea target, int uiOffset) {
    ((DefaultCaret) target.getCaret()).setUpdatePolicy(DefaultCaret.ALWAYS_UPDATE);
    target.setCaretPosition(uiOffset);
    new PasteKeyPressedHandler(target).handle();
  }

  private static void assertItalic(TextEditArea area, int modelFrom, int modelToExclusive, boolean expected) {
    WrappedDocument wd = area.getWrappedDocument();
    String plain = area.getPlainText();
    for (int i = modelFrom; i < modelToExclusive; i++) {
      AttributeSet attrs = wd.getCharacterElement(wd.fromModel(i)).getAttributes();
      boolean actual = StyleConstants.isItalic(attrs) || attrs.isDefined(HTML.Tag.I);
      assertEquals(expected, actual,
          "italic mismatch at model index " + i + " ('" + plain.charAt(i) + "') in '" + plain.replace("\n", "\\n") + "'");
    }
  }

  private static void paintForViewInspection(TextEditArea text) {
    onEdt(() -> {
      text.setSize(600, 200);
      BufferedImage img = new BufferedImage(600, 200, BufferedImage.TYPE_INT_ARGB);
      Graphics2D g = img.createGraphics();
      text.paint(g);
      g.dispose();
    });
  }

  private static void assertRenderedFontFamily(TextEditArea text, int uiFrom, int uiToExclusive, String expectedFamily) {
    paintForViewInspection(text);
    View root = text.getUI().getRootView(text);
    for (int offset = uiFrom; offset < uiToExclusive; offset++) {
      String actual = findGlyphFontFamilyAt(root, offset);
      assertEquals(expectedFamily, actual,
          "rendered font family mismatch at UI offset " + offset + " in '" + text.getPlainText() + "'");
    }
  }

  private static void assertRenderedFontFamilyNot(TextEditArea text, int uiFrom, int uiToExclusive, String unexpectedFamily) {
    paintForViewInspection(text);
    View root = text.getUI().getRootView(text);
    for (int offset = uiFrom; offset < uiToExclusive; offset++) {
      String actual = findGlyphFontFamilyAt(root, offset);
      assertNotEquals(unexpectedFamily, actual,
          "rendered font family at UI offset " + offset + " must not be " + unexpectedFamily);
    }
  }

  private static String findGlyphFontFamilyAt(View view, int offset) {
    if (view instanceof GlyphView glyph && view.getStartOffset() <= offset && offset < view.getEndOffset()) {
      return glyph.getFont().getFamily();
    }
    for (int i = 0; i < view.getViewCount(); i++) {
      String found = findGlyphFontFamilyAt(view.getView(i), offset);
      if (found != null) {
        return found;
      }
    }
    return null;
  }
}
