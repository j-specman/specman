package specman.editarea.keylistener;

import classman.classdiagram.clipboard.ClassDiagramTransferable;
import specman.ChangeSet;
import specman.clipboard.SpecmanStepsTransferable;
import specman.clipboard.SpecmanTextTransferable;
import specman.clipboard.SpecmanTableTransferable;
import specman.editarea.TextEditArea;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedElement;
import specman.editarea.document.WrappedPosition;
import specman.editarea.document.WrappedBadLocationException;
import specman.editarea.markups.TextMarkup;
import specman.model.v002.Markup_V002;
import specman.undo.manager.UndoRecording;
import specman.model.v002.TextEditAreaModel_V002;
import specman.view.AbstractSchrittView;

import static specman.Specman.editor;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.TransferHandler;
import javax.swing.text.AttributeSet;
import javax.swing.text.Element;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;
import javax.swing.text.html.CSS;
import javax.swing.text.html.HTML;

import static specman.ChangeSet.changeset;

public class PasteKeyPressedHandler extends AbstractKeyEventHandler {
  public PasteKeyPressedHandler(TextEditArea textArea) {
    this(textArea, null);
  }

  public PasteKeyPressedHandler(TextEditArea textArea, KeyEvent keyEvent) {
    super(textArea, keyEvent);
  }

  public static void pasteStepsIfInClipboard() {
    Transferable contents;
    try {
      contents = editor().clipboard().getContents(null);
    }
    catch (IllegalStateException ignored) {
      return;
    }
    if (contents != null && contents.isDataFlavorSupported(SpecmanStepsTransferable.SPECMAN_STEPS_FLAVOR)) {
      editor().pasteStepsAfter(null);
    }
  }

  public void handle() {
    try (UndoRecording ur = editor().composeUndo()) {
      Clipboard clipboard = editor().clipboard();
      Transferable contents = clipboard.getContents(null);
      if (contents != null) {
        if (contents.isDataFlavorSupported(SpecmanTextTransferable.SPECMAN_TEXT_FLAVOR)) {
          consumeEvent();
          prepareInsertionOverSelection(event);
          TextEditAreaModel_V002 model = (TextEditAreaModel_V002)
              contents.getTransferData(SpecmanTextTransferable.SPECMAN_TEXT_FLAVOR);
          pasteFormatted(model, contents);
          return;
        }
        // Checked before the imageFlavor fallback below, which a copied class diagram offers as well
        if (contents.isDataFlavorSupported(ClassDiagramTransferable.CLASS_DIAGRAM_FLAVOR)) {
          consumeEvent();
          editor().pasteClassmanInto(textArea);
          return;
        }
        // Checked before the stringFlavor fallback below, which would otherwise swallow a
        // copied table as its raw serialized text (SpecmanTableTransferable also supports
        // stringFlavor, for interop with pasting into a plain text editor).
        if (contents.isDataFlavorSupported(SpecmanTableTransferable.SPECMAN_TABLE_FLAVOR)) {
          consumeEvent();
          editor().pasteTableInto(textArea);
          return;
        }
        // Checked before the stringFlavor fallback below, which would otherwise swallow
        // copied steps as their raw serialized text (SpecmanStepsTransferable also supports
        // stringFlavor, for interop with pasting into a plain text editor).
        if (contents.isDataFlavorSupported(SpecmanStepsTransferable.SPECMAN_STEPS_FLAVOR)) {
          consumeEvent();
          AbstractSchrittView step = editor().findeSchritt(textArea);
          if (step == null || step.allowsClipboardOperations()) {
            editor().pasteStepsAfter(step);
          }
          return;
        }
        // External content (Word etc.): strip to plain text to avoid messy HTML and insert directly.
        if (contents.isDataFlavorSupported(DataFlavor.stringFlavor)) {
          consumeEvent();
          prepareInsertionOverSelection(event);
          String stringOnly = (String) contents.getTransferData(DataFlavor.stringFlavor);
          pastePlainText(stringOnly);
          return;
        }
        if (contents.isDataFlavorSupported(DataFlavor.imageFlavor)) {
          consumeEvent();
          BufferedImage image = (BufferedImage) contents.getTransferData(DataFlavor.imageFlavor);
          textArea.addImage(image);
        }
      }
    }
    catch(Exception x) {
      x.printStackTrace();
    }
  }

  private void pastePlainText(String text) {
    if (text == null) {
      return;
    }
    String normalized = text.replace("\r\n", "\n").replace("\r", "\n");
    textArea.replaceSelection("");
    int insertStart = textArea.getCaretPosition();
    int docLenBefore = textArea.getDocument().getLength();
    textArea.replaceSelection(normalized);
    int insertedLength = textArea.getDocument().getLength() - docLenBefore;
    applyChangesetBackgroundIfTracking(insertStart, insertedLength);
  }

  private void pasteFormatted(TextEditAreaModel_V002 model, Transferable specmanTransferable) throws Exception {
    List<Markup_V002> steplinkOnlyMarkups = createSteplinkOnlyMarkups(model);
    TextEditAreaModel_V002 formattingOnly = new TextEditAreaModel_V002(
        model.text, model.plainText, new ArrayList<>(), (specman.ChangeInfo) null);
    TextEditArea temp = new TextEditArea(formattingOnly, textArea.getFont());
    stripBackgroundAttributes(temp);
    if (hasMultipleParagraphs(temp)) {
      pasteMultipleParagraphs(temp, steplinkOnlyMarkups);
    }
    else {
      pasteSingleParagraph(temp, steplinkOnlyMarkups, specmanTransferable);
    }
    AbstractSchrittView step = editor().findeSchritt(textArea);
    if (step != null) {
      step.registerAllExistingStepnumbers();
    }
  }

  private List<Markup_V002> createSteplinkOnlyMarkups(TextEditAreaModel_V002 model) {
    if (model.markups != null) {
      ChangeSet targetChangeset = isTrackingChanges() ? changeset() : null;
      return model.markups.stream()
        .filter(m -> m.type.isSteplink())
        .map(m -> m.assign(targetChangeset))
        .collect(Collectors.toList());
    }
    return new ArrayList<>();
  }

  /** Pastes multi-paragraph content via an in-memory temporary clipboard using Swing's
   * TransferHandler, which preserves HTML structure and paragraph types without touching
   * the user's system clipboard. In change tracking mode the changeset color is applied
   * explicitly to the inserted range; Steplink colors are re-applied explicitly as well. */
  private void pasteMultipleParagraphs(TextEditArea temp, List<Markup_V002> steplinkOnlyMarkups) {
    if (!isTrackingChanges() && getSelectionStart() != getSelectionEnd()) {
      textArea.replaceSelection("");
    }
    int insertStart = textArea.getCaretPosition();
    int caretModelBefore = getWrappedCaretPosition().toModel();
    int docLenBefore = textArea.getDocument().getLength();
    temp.selectAll();
    Clipboard tempClipboard = new Clipboard("specman-paste-temp");
    temp.getTransferHandler().exportToClipboard(temp, tempClipboard, TransferHandler.COPY);
    textArea.getTransferHandler().importData(
        new TransferHandler.TransferSupport(textArea, tempClipboard.getContents(null)));
    int insertedLength = textArea.getDocument().getLength() - docLenBefore;
    applyChangesetBackgroundIfTracking(insertStart, insertedLength);
    if (!steplinkOnlyMarkups.isEmpty()) {
      boolean leadingNewlineInserted = insertedLength > temp.getPlainText().length() + 1;
      int offset = leadingNewlineInserted ? caretModelBefore + 1 : caretModelBefore;
      applySteplinkColors(steplinkOnlyMarkups, offset);
    }
  }

  /** Pastes single-paragraph content as plain text, then restores character formatting
   * (bold, italic etc.) from the source without background attributes, and explicitly
   * applies the changeset background color in change tracking mode (e.g. when pasting
   * right before an untracked Steplink where input attributes skip the change color). */
  private void pasteSingleParagraph(TextEditArea temp, List<Markup_V002> nonChangeMarkups,
                                    Transferable specmanTransferable) throws Exception {
    textArea.replaceSelection("");
    int insertModelPos = getWrappedCaretPosition().toModel();
    int insertStart = textArea.getCaretPosition();
    int docLenBefore = textArea.getDocument().getLength();
    String plainText = (String) specmanTransferable.getTransferData(DataFlavor.stringFlavor);
    textArea.replaceSelection(plainText);
    int insertedLength = textArea.getDocument().getLength() - docLenBefore;
    applyCharacterFormatting(temp, insertStart, insertedLength);
    applyChangesetBackgroundIfTracking(insertStart, insertedLength);
    applySteplinkColors(nonChangeMarkups, insertModelPos);
  }

  private void applyChangesetBackgroundIfTracking(int start, int length) {
    if (isTrackingChanges() && length > 0) {
      ((StyledDocument) textArea.getDocument())
          .setCharacterAttributes(start, length, changeset().textBackground(), false);
    }
  }

  private record StyledRun(String text, AttributeSet attributes) {}

  private void applyCharacterFormatting(TextEditArea source, int insertStart, int insertedLength) {
    if (insertedLength <= 0) {
      return;
    }
    StyledDocument targetDoc = (StyledDocument) textArea.getDocument();
    boolean targetInPre = hasAncestorTag(targetDoc.getCharacterElement(insertStart), HTML.Tag.PRE);
    List<StyledRun> runs = collectStyledRuns(source, targetInPre);
    String insertedText = readTextOrNull(targetDoc, insertStart, insertedLength);
    if (runs.isEmpty() || insertedText == null) {
      return;
    }
    if (insertedText.equals(combinedText(runs))) {
      applyRunsSequentially(targetDoc, insertStart, runs);
    }
    else {
      applyRunsWithWhitespaceAlignment(targetDoc, insertStart, insertedText, runs);
    }
  }

  private List<StyledRun> collectStyledRuns(TextEditArea source, boolean targetInPre) {
    WrappedDocument sourceDoc = source.getWrappedDocument();
    StyledDocument sourceStyledDoc = (StyledDocument) source.getDocument();
    List<WrappedElement> leaves = new ArrayList<>();
    collectLeaves(sourceDoc.getRootElements().get(0), leaves); // skip bidi root
    List<StyledRun> runs = new ArrayList<>();
    for (WrappedElement leaf : leaves) {
      String text = readLeafText(sourceDoc, leaf);
      if (text == null || text.isEmpty() || "\n".equals(text)) {
        continue;
      }
      runs.add(new StyledRun(text, effectiveAttributes(leaf, sourceStyledDoc, targetInPre)));
    }
    return runs;
  }

  /** Strips background attributes and preserves {@code Monospaced} inherited from a source
   * {@code <pre>} block when pasting into a non-{@code <pre>} target without an explicit font. */
  private static AttributeSet effectiveAttributes(WrappedElement leaf, StyledDocument sourceDoc,
                                                  boolean targetInPre) {
    SimpleAttributeSet attrs = withoutBackground(leaf.getAttributes());
    if (!targetInPre
        && !hasExplicitFontFamily(attrs)
        && hasAncestorTag(sourceDoc.getCharacterElement(leaf.getStartOffset().unwrap()), HTML.Tag.PRE)) {
      StyleConstants.setFontFamily(attrs, "Monospaced");
    }
    return attrs;
  }

  private static void applyRunsSequentially(StyledDocument targetDoc, int insertStart, List<StyledRun> runs) {
    int targetPos = insertStart;
    for (StyledRun run : runs) {
      targetDoc.setCharacterAttributes(targetPos, run.text.length(), run.attributes, false);
      targetPos += run.text.length();
    }
  }

  /** HTML round-tripping can strip leading whitespace or collapse consecutive spaces in
   * non-{@code <pre>} text, making {@code runs} shorter than {@code insertedText}. Walk both
   * in lockstep so formatting stays aligned with the inserted characters. */
  private static void applyRunsWithWhitespaceAlignment(StyledDocument targetDoc, int insertStart,
                                                       String insertedText, List<StyledRun> runs) {
    int cursor = 0;
    for (int runIndex = 0; runIndex < runs.size() && cursor < insertedText.length(); runIndex++) {
      StyledRun run = runs.get(runIndex);
      if (!isHorizontalWhitespace(run.text.charAt(0))) {
        cursor = skipHorizontalWhitespace(insertedText, cursor);
      }
      int spanStart = cursor;
      cursor = advancePastRun(insertedText, cursor, runs, runIndex);
      if (cursor > spanStart) {
        targetDoc.setCharacterAttributes(insertStart + spanStart, cursor - spanStart, run.attributes, false);
      }
    }
  }

  private static int advancePastRun(String insertedText, int cursor, List<StyledRun> runs, int runIndex) {
    String runText = runs.get(runIndex).text;
    for (int i = 0; i < runText.length() && cursor < insertedText.length(); i++) {
      char expected = runText.charAt(i);
      if (insertedText.charAt(cursor) == expected) {
        cursor++;
        // A single space in HTML can correspond to multiple collapsed spaces in the plain text.
        if (expected == ' ' && nextCharAcrossRuns(runs, runIndex, i) != ' ') {
          cursor = skipHorizontalWhitespace(insertedText, cursor);
        }
      }
      else if (isHorizontalWhitespace(insertedText.charAt(cursor)) && !isHorizontalWhitespace(expected)) {
        cursor = skipHorizontalWhitespace(insertedText, cursor);
        if (cursor < insertedText.length() && insertedText.charAt(cursor) == expected) {
          cursor++;
        }
      }
      else {
        cursor++;
      }
    }
    return cursor;
  }

  private static String readLeafText(WrappedDocument doc, WrappedElement leaf) {
    try {
      int length = leaf.getEndOffset().distance(leaf.getStartOffset());
      return doc.getText(leaf.getStartOffset(), length);
    }
    catch (Exception ignored) {
      return null;
    }
  }

  private static String readTextOrNull(StyledDocument doc, int start, int length) {
    try {
      return doc.getText(start, length);
    }
    catch (Exception ignored) {
      return null;
    }
  }

  private static String combinedText(List<StyledRun> runs) {
    StringBuilder combined = new StringBuilder();
    for (StyledRun run : runs) {
      combined.append(run.text);
    }
    return combined.toString();
  }

  private static int skipHorizontalWhitespace(String text, int cursor) {
    while (cursor < text.length() && isHorizontalWhitespace(text.charAt(cursor))) {
      cursor++;
    }
    return cursor;
  }

  private static boolean hasAncestorTag(Element element, HTML.Tag tag) {
    for (Element cur = element; cur != null; cur = cur.getParentElement()) {
      if (tag.equals(cur.getAttributes().getAttribute(StyleConstants.NameAttribute))) {
        return true;
      }
    }
    return false;
  }

  private static boolean hasExplicitFontFamily(AttributeSet attrs) {
    return attrs.isDefined(StyleConstants.FontFamily)
        || attrs.isDefined(CSS.Attribute.FONT_FAMILY)
        || (attrs.getAttribute(HTML.Tag.FONT) instanceof AttributeSet fontAttrs
            && fontAttrs.isDefined(HTML.Attribute.FACE));
  }

  private static boolean isHorizontalWhitespace(char c) {
    return c == ' ' || c == '\t';
  }

  private static char nextCharAcrossRuns(List<StyledRun> runs, int runIndex, int charIndex) {
    StyledRun current = runs.get(runIndex);
    if (charIndex + 1 < current.text.length()) {
      return current.text.charAt(charIndex + 1);
    }
    if (runIndex + 1 < runs.size()) {
      return runs.get(runIndex + 1).text.charAt(0);
    }
    return '\0';
  }

  private void stripBackgroundAttributes(TextEditArea area) {
    WrappedDocument doc = area.getWrappedDocument();
    StyledDocument styled = (StyledDocument) area.getDocument();
    List<WrappedElement> leaves = new ArrayList<>();
    collectLeaves(doc.getRootElements().get(0), leaves);
    for (WrappedElement leaf : leaves) {
      int start = leaf.getStartOffset().unwrap();
      int len = leaf.getEndOffset().unwrap() - start;
      if (len > 0) {
        styled.setCharacterAttributes(start, len, withoutBackground(leaf.getAttributes()), true);
      }
    }
  }

  private static SimpleAttributeSet withoutBackground(AttributeSet attrs) {
    SimpleAttributeSet cleaned = new SimpleAttributeSet();
    Enumeration<?> names = attrs.getAttributeNames();
    while (names.hasMoreElements()) {
      Object key = names.nextElement();
      if (isBackgroundAttribute(key)) {
        continue;
      }
      Object value = attrs.getAttribute(key);
      if (value instanceof AttributeSet nested) {
        SimpleAttributeSet cleanedNested = withoutBackground(nested);
        if (cleanedNested.getAttributeCount() == 0 && HTML.Tag.SPAN.equals(key)) {
          continue;
        }
        cleaned.addAttribute(key, cleanedNested);
      }
      else {
        cleaned.addAttribute(key, value);
      }
    }
    return cleaned;
  }

  private static boolean isBackgroundAttribute(Object key) {
    return CSS.Attribute.BACKGROUND_COLOR.equals(key)
        || CSS.Attribute.BACKGROUND.equals(key)
        || StyleConstants.Background.equals(key)
        || HTML.Attribute.BGCOLOR.equals(key);
  }

  /** Applies Steplink background colors directly to specific spans with merge mode,
   * without MarkupBackgroundStyleInitializer's standardSection reset that would
   * overwrite the changeset yellow on surrounding text. */
  private void applySteplinkColors(List<Markup_V002> markups, int insertModelPos) {
    WrappedDocument wd = getWrappedDocument();
    StyledDocument doc = (StyledDocument) textArea.getDocument();
    for (Markup_V002 m : markups) {
      AttributeSet style = TextMarkup.toBackground(m.type, m.changeset);
      int from = wd.fromModel(insertModelPos + m.from).unwrap();
      doc.setCharacterAttributes(from, m.to - m.from + 1, style, false);
    }
  }

  private void collectLeaves(WrappedElement e, List<WrappedElement> leaves) {
    if (e.getElementCount() == 0) {
      leaves.add(e);
    }
    else {
      for (int i = 0; i < e.getElementCount(); i++) collectLeaves(e.getElement(i), leaves);
    }
  }

  private boolean hasMultipleParagraphs(TextEditArea temp) {
    WrappedDocument doc = temp.getWrappedDocument();
    WrappedPosition firstContent = firstNonNewline(doc, doc.start(), doc.end());
    WrappedPosition lastContent = lastNonNewline(doc, doc.end(), doc.start());
    if (firstContent == null || lastContent == null || !lastContent.greater(firstContent)) {
      return false;
    }
    WrappedElement firstPara = doc.getParagraphElement(firstContent);
    WrappedElement lastPara = doc.getParagraphElement(lastContent);
    return !firstPara.getStartOffset().equals(lastPara.getStartOffset());
  }

  private WrappedPosition firstNonNewline(WrappedDocument doc, WrappedPosition from, WrappedPosition to) {
    for (WrappedPosition p = from; !p.greater(to); p = p.inc()) {
      if (!isNewline(doc, p)) {
        return p;
      }
    }
    return null;
  }

  private WrappedPosition lastNonNewline(WrappedDocument doc, WrappedPosition from, WrappedPosition to) {
    for (WrappedPosition p = from; !p.less(to); p = p.dec()) {
      if (!isNewline(doc, p)) {
        return p;
      }
    }
    return null;
  }

  private boolean isNewline(WrappedDocument doc, WrappedPosition p) {
    try {
      return "\n".equals(doc.getText(p, 1));
    }
    catch (WrappedBadLocationException e) {
      return true; // position at or beyond document boundary — treat as newline to stop iteration
    }
  }
}
