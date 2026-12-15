package specman.editarea.keylistener;

import classman.classdiagram.clipboard.ClassDiagramTransferable;
import specman.ChangeSet;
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
import static specman.editarea.document.WrappedDocumentUtil.stripBackgroundAndDeletionAttributes;

import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.DataFlavor;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Collectors;

import javax.swing.text.AttributeSet;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledDocument;

import static specman.ChangeSet.changeset;

public class PasteKeyPressedHandler extends AbstractKeyEventHandler {
  PasteKeyPressedHandler(TextEditArea textArea, KeyEvent keyEvent) {
    super(textArea, keyEvent);
  }

  /** Performs the same clipboard paste into {@code textArea} as Cmd+V / Ctrl+V (used by the Edit -> Paste menu action). */
  public static void pasteInto(TextEditArea textArea) {
    new PasteKeyPressedHandler(textArea, null).handle();
  }

  void handle() {
    if (!isEditable()) {
      consumeEvent();
      return;
    }
    try (UndoRecording ur = editor().composeUndo()) {
      Clipboard clipboard = editor().clipboard();
      Transferable contents = clipboard.getContents(null);
      if (contents != null) {
        if (contents.isDataFlavorSupported(SpecmanTextTransferable.SPECMAN_TEXT_FLAVOR)) {
          consumeEvent();
          TextEditAreaModel_V002 model = (TextEditAreaModel_V002)
              contents.getTransferData(SpecmanTextTransferable.SPECMAN_TEXT_FLAVOR);
          pasteFormatted(model, contents, clipboard);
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
        // External content (Word, browser, etc.): insert as plain text to avoid messy external HTML,
        // while keeping change tracking intact and leaving the user's clipboard untouched.
        if (contents.isDataFlavorSupported(DataFlavor.stringFlavor)) {
          consumeEvent();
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

  private void consumeEvent() {
    if (event != null) {
      event.consume();
    }
  }

  private void prepareSelectionForPaste() {
    if (isTrackingChanges()) {
      markSelectedTextAsDeletedInModificationMode();
      textArea.ensureChangeInputAttributes();
    }
    else {
      textArea.replaceSelection("");
    }
  }

  private void pastePlainText(String plainText) {
    prepareSelectionForPaste();
    textArea.replaceSelection(plainText);
  }

  private void pasteFormatted(TextEditAreaModel_V002 model, Transferable specmanTransferable, Clipboard clipboard) throws Exception {
    List<Markup_V002> steplinkOnlyMarkups = createSteplinkOnlyMarkups(model);
    TextEditAreaModel_V002 formattingOnly = new TextEditAreaModel_V002(
        model.text, model.plainText, new ArrayList<>(), (specman.ChangeInfo) null);
    TextEditArea temp = new TextEditArea(formattingOnly, textArea.getFont());
    stripBackgroundAndDeletionFormatting(temp);
    if (hasMultipleParagraphs(temp)) {
      pasteMultipleParagraphs(temp, steplinkOnlyMarkups, specmanTransferable, clipboard);
    }
    else {
      pasteSingleParagraph(temp, steplinkOnlyMarkups, specmanTransferable);
    }
    AbstractSchrittView step = editor().findeSchritt(textArea);
    if (step != null) {
      step.registerAllExistingStepnumbers();
    }
  }

  /** Strips stale background-color styles (including inline {@code <span style="background-color: ...">})
   * and deletion strikethrough from every leaf in {@code temp}, so neither single-paragraph nor
   * multi-paragraph pastes carry transparent or foreign background spans that would mask change-mode coloring. */
  private void stripBackgroundAndDeletionFormatting(TextEditArea temp) {
    WrappedDocument doc = temp.getWrappedDocument();
    StyledDocument styledDoc = (StyledDocument) temp.getDocument();
    List<WrappedElement> leaves = new ArrayList<>();
    collectLeaves(doc.getRootElements().get(0), leaves);
    for (WrappedElement leaf : leaves) {
      int start = leaf.getStartOffset().unwrap();
      int length = leaf.getEndOffset().distance(leaf.getStartOffset());
      if (length <= 0) {
        continue;
      }
      SimpleAttributeSet cleaned = new SimpleAttributeSet(leaf.getAttributes());
      stripBackgroundAndDeletionAttributes(cleaned);
      styledDoc.setCharacterAttributes(start, length, cleaned, true);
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

  /** Pastes multi-paragraph content via the clipboard copy/paste path, which preserves
   * HTML structure and paragraph types. Formatting comes for free; in change tracking
   * mode the changeset color must be applied explicitly to the inserted range.
   * The clipboard is temporarily replaced with the temp area's content for the paste,
   * and must be restored to the original Specman transferable afterwards.
   * Background colors (Steplinks, changeset) are stripped by WysiwygHTMLEditorKit
   * during paste and must be re-applied explicitly. */
  private void pasteMultipleParagraphs(TextEditArea temp, List<Markup_V002> steplinkOnlyMarkups,
                                       Transferable specmanTransferable, Clipboard clipboard) {
    prepareSelectionForPaste();
    int insertStart = textArea.getCaretPosition();
    int caretModelBefore = getWrappedCaretPosition().toModel();
    int lengthBefore = textArea.getDocument().getLength();
    temp.selectAll();
    temp.copy();
    textArea.paste();
    int insertedLength = textArea.getDocument().getLength() - lengthBefore;
    if (isTrackingChanges() && insertedLength > 0) {
      applyChangeTrackingStyle(insertStart, insertedLength);
    }
    if (!steplinkOnlyMarkups.isEmpty()) {
      int offset = caretModelBefore + 1; // +1 for leading structural \n that paste inserts
      applySteplinkColors(steplinkOnlyMarkups, offset);
    }
    clipboard.setContents(specmanTransferable, null);
  }

  /** Pastes single-paragraph content as plain text, then restores character formatting
   * (bold, italic etc.) from the source. In change tracking mode the active changeset
   * background is explicitly applied over the pasted range after character formatting
   * so no copied style attributes can drop or override it. */
  private void pasteSingleParagraph(TextEditArea temp, List<Markup_V002> nonChangeMarkups,
                                    Transferable specmanTransferable) throws Exception {
    prepareSelectionForPaste();
    int insertModelPos = getWrappedCaretPosition().toModel();
    int insertStart = textArea.getCaretPosition();
    String plainText = specmanTransferable.isDataFlavorSupported(DataFlavor.stringFlavor)
        ? (String) specmanTransferable.getTransferData(DataFlavor.stringFlavor)
        : temp.getPlainText();
    textArea.replaceSelection(plainText);
    applyCharacterFormatting(temp, insertStart, plainText.length());
    if (isTrackingChanges() && !plainText.isEmpty()) {
      applyChangeTrackingStyle(insertStart, plainText.length());
    }
    applySteplinkColors(nonChangeMarkups, insertModelPos);
  }

  private void applyChangeTrackingStyle(int offset, int length) {
    MutableAttributeSet changedStyle = new SimpleAttributeSet(changeset().textBackground());
    StyleConstants.setStrikeThrough(changedStyle, false);
    ((StyledDocument) textArea.getDocument()).setCharacterAttributes(offset, length, changedStyle, false);
  }

  private void applyCharacterFormatting(TextEditArea source, int insertStart, int insertedLength) {
    WrappedDocument sourceDoc = source.getWrappedDocument();
    StyledDocument targetDoc = (StyledDocument) textArea.getDocument();
    List<WrappedElement> leaves = new ArrayList<>();
    collectLeaves(sourceDoc.getRootElements().get(0), leaves); // skip bidi root
    int targetPos = insertStart;
    int insertEnd = insertStart + insertedLength;
    for (WrappedElement leaf : leaves) {
      int length = leaf.getEndOffset().distance(leaf.getStartOffset());
      try {
        String text = sourceDoc.getText(leaf.getStartOffset(), length);
        if ("\n".equals(text)) continue;
        if (text.endsWith("\n")) {
          text = text.substring(0, text.length() - 1);
        }
        int applyLen = Math.min(text.length(), insertEnd - targetPos);
        if (applyLen <= 0) break;
        SimpleAttributeSet attrsWithoutBg = new SimpleAttributeSet(leaf.getAttributes());
        stripBackgroundAndDeletionAttributes(attrsWithoutBg);
        targetDoc.setCharacterAttributes(targetPos, applyLen, attrsWithoutBg, false);
        targetPos += applyLen;
      }
      catch (Exception ignored) {}
    }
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
