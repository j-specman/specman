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
    applyCharacterFormatting(temp, insertStart);
    applyChangesetBackgroundIfTracking(insertStart, insertedLength);
    applySteplinkColors(nonChangeMarkups, insertModelPos);
  }

  private void applyChangesetBackgroundIfTracking(int start, int length) {
    if (isTrackingChanges() && length > 0) {
      ((StyledDocument) textArea.getDocument())
          .setCharacterAttributes(start, length, changeset().textBackground(), false);
    }
  }

  private void applyCharacterFormatting(TextEditArea source, int insertStart) {
    WrappedDocument sourceDoc = source.getWrappedDocument();
    StyledDocument targetDoc = (StyledDocument) textArea.getDocument();
    List<WrappedElement> leaves = new ArrayList<>();
    collectLeaves(sourceDoc.getRootElements().get(0), leaves); // skip bidi root
    int targetPos = insertStart;
    for (WrappedElement leaf : leaves) {
      int length = leaf.getEndOffset().distance(leaf.getStartOffset());
      try {
        String text = sourceDoc.getText(leaf.getStartOffset(), length);
        if ("\n".equals(text)) continue;
        targetDoc.setCharacterAttributes(targetPos, text.length(), withoutBackground(leaf.getAttributes()), false);
        targetPos += text.length();
      }
      catch (Exception ignored) {}
    }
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
