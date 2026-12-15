package specman.editarea.keylistener;

import specman.EditorI;
import specman.editarea.StepnumberLink;
import specman.editarea.TextEditArea;
import specman.editarea.TextEditAreaAccessMixin;
import specman.editarea.document.WrappedDocument;
import specman.editarea.document.WrappedElement;
import specman.editarea.document.WrappedPosition;
import specman.undo.UndoableStepnumberLinkRemoved;
import specman.undo.manager.UndoRecording;
import specman.view.AbstractSchrittView;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;

import static specman.ChangeSet.changeset;
import static specman.Specman.editor;
import static specman.editarea.document.WrappedDocumentUtil.elementHatAenderungshintergrund;
import static specman.editarea.document.WrappedDocumentUtil.elementHatDurchgestrichenenText;
import static specman.editarea.document.WrappedDocumentUtil.hasNestedInlineBackground;
import static specman.editarea.document.WrappedDocumentUtil.stepnumberLinkChangedStyleSet;
import static specman.editarea.document.WrappedDocumentUtil.stepnumberLinkStyleSet;
import static specman.editarea.document.WrappedDocumentUtil.stripBackgroundAndDeletionAttributes;

public class AbstractKeyHandler implements TextEditAreaAccessMixin {
  protected final TextEditArea textArea;

  protected AbstractKeyHandler(TextEditArea textArea) {
    this.textArea = textArea;
  }

  @Override
  public TextEditArea textArea() { return textArea; }

  protected boolean shouldPreventActionInsideStepnumberLink() {
    if (stepnumberLinkStyleSetAt(getWrappedSelectionStart()) || stepnumberLinkStyleSetAt(getWrappedSelectionEnd())) {
      if (isCaretInsideSelection()) {
        return true;
      }

      for (WrappedPosition i = getWrappedSelectionStart(); i.less(getWrappedSelectionEnd()); i = i.inc()) {
        if (stepnumberLinkStyleSetAt(i)) {
          if (getStartOffsetFromPosition(i).less(getWrappedSelectionStart()) ||
            getEndOffsetFromPosition(i).greater(getWrappedSelectionEnd())) {
            return true;
          }
        }
      }
    }
    return false;
  }

  protected boolean isCaretInsideSelection() {
    WrappedPosition linkStyleStart = getStartOffsetFromPosition(getWrappedSelectionEnd());
    WrappedPosition linkStyleEnd = getEndOffsetFromPosition(getWrappedSelectionEnd());
    return getWrappedSelectionStart().equals(getWrappedSelectionEnd()) &&
      getWrappedSelectionEnd().less(linkStyleEnd) &&
      getWrappedSelectionStart().greater(linkStyleStart);
  }

  protected boolean skipToStepnumberLinkEnd() {
    WrappedPosition selectionEnd = getWrappedSelectionEnd();
    if (stepnumberLinkStyleSetAt(selectionEnd)) {
      setCaretPosition(getEndOffsetFromPosition(selectionEnd).unwrap());
      return true;
    }
    return false;
  }

  protected boolean skipToStepnumberLinkStart() {
    WrappedPosition selectionStart = getWrappedSelectionStart();
    if (!selectionStart.isZero() && stepnumberLinkStyleSetAt(selectionStart.dec())) {
      setCaretPosition(getStartOffsetFromPosition(selectionStart.dec()).unwrap());
      return true;
    }
    return false;
  }

  protected void markRangeAsDeleted(WrappedPosition deleteStart, int deleteLength, MutableAttributeSet deleteStyle) {
    WrappedDocument doc = getWrappedDocument();
    WrappedPosition end = deleteStart.inc(deleteLength);
    for (WrappedPosition pos = deleteStart; pos.less(end); ) {
      WrappedElement el = doc.getCharacterElement(pos);
      WrappedPosition chunkEnd = el.getEndOffset().min(end);
      int chunkLen = chunkEnd.distance(pos);
      if (chunkLen <= 0) {
        break;
      }
      if (hasNestedInlineBackground(el.getAttributes())) {
        SimpleAttributeSet cleaned = new SimpleAttributeSet(el.getAttributes());
        stripBackgroundAndDeletionAttributes(cleaned);
        cleaned.addAttributes(deleteStyle);
        doc.setCharacterAttributes(pos, chunkLen, cleaned, true);
      }
      else {
        doc.setCharacterAttributes(pos, chunkLen, deleteStyle, false);
      }
      pos = chunkEnd;
    }
  }

  /**
   * This handles the deletion/mark as deletion of text. <p>
   * When looping backwards through the selected text, there's no need to worry
   * about the next text position being moved because of a deletion.
   * <p>
   * When deleting a range there can be the following items in it: <p>
   * - Normal text - White Background - Gets marked as deleted <p>
   * - Changed text - Yellow Background - Gets deleted <p>
   * - Marked as deleted text - Yellow Background with strikethrough - No changes
   */
  protected WrappedPosition handleTextDeletion(int pStartOffset, int pEndOffset) {
    WrappedPosition startOffset = getWrappedDocument().fromUI(pStartOffset);
    WrappedPosition endOffset = getWrappedDocument().fromUI(pEndOffset);
    WrappedPosition maxDeletionMarked = endOffset.copy();

    if (pStartOffset <= 0) {
      setCaretPosition(1);
      return maxDeletionMarked;
    }

    EditorI editor = editor();

    try (UndoRecording ur = editor.composeUndo()) {
      for (WrappedPosition currentEndPosition = endOffset; currentEndPosition.greater(startOffset); ) { // The missing position-- is intended, see below
        WrappedElement element = getWrappedDocument().getCharacterElement(currentEndPosition.dec()); // -1 since we look at the previous character
        WrappedPosition linkStilStart = element.getStartOffset();
        WrappedPosition linkStilEnd = element.getEndOffset();
        WrappedPosition currentStartPosition = startOffset.max(linkStilStart);
        int length = currentEndPosition.distance(currentStartPosition);

        if (length < 1) {
          throw new RuntimeException("Deletion length <= 1. There seems to be a bug in this method().");
        }

        if (elementIsChangedButNotMarkedAsDeleted(element)) {
          if (stepnumberLinkChangedStyleSet(element)) {
            removeTextAndUnregisterStepnumberLinks(linkStilStart, linkStilEnd);
          }
          else {
            removeTextAndUnregisterStepnumberLinks(currentStartPosition, currentEndPosition);
          }
        }
        else {
          if (elementHatDurchgestrichenenText(element)) { // No need to reapply deletedStyle if it's already set
            if (stepnumberLinkChangedStyleSetAt(currentStartPosition)) {
              setCaretPosition(linkStilStart.unwrap());
            }
            else {
              setCaretPosition(currentStartPosition.unwrap());
            }
          }
          else if (stepnumberLinkNormalStyleSetAt(currentStartPosition)) {
            markRangeAsDeleted(linkStilStart, linkStilEnd.distance(linkStilStart), changeset().getDeletedStepnumberLinkStyle());
            maxDeletionMarked = maxDeletionMarked.max(linkStilEnd);
            setCaretPosition(linkStilStart.unwrap());
          }
          else {
            markRangeAsDeleted(currentStartPosition, length, changeset().getDeletedStyle());
            setCaretPosition(currentStartPosition.unwrap());
          }
        }

        currentEndPosition = currentEndPosition.dec(length); // Skip already processed positions
      }
    }

    return maxDeletionMarked;
  }

  /** Deletes added text and marks untracked text as deleted in {@code [startOffset, endOffset)}, then places
   * the caret right behind any remaining marked-as-deleted characters. */
  protected void deleteOrMarkRangeAndMoveCaretBehind(int startOffset, int endOffset) {
    int lengthBefore = getWrappedDocument().getLength();
    WrappedPosition maxDeleteMark = handleTextDeletion(startOffset, endOffset);

    // Characters added in change mode are removed for real, which moves the following text to the left.
    // Only characters marked as deleted stay and the caret has to move behind them.
    int removedLength = lengthBefore - getWrappedDocument().getLength();
    maxDeleteMark = maxDeleteMark.dec(removedLength);

    // If the deleted text reaches up to the very end of the text area's content,
    // we can't move the caret beyond that position.
    if (!maxDeleteMark.exists()) {
      maxDeleteMark = getWrappedDocument().end();
    }
    setCaretPosition(maxDeleteMark.unwrap());
  }

  protected void removeTextAndUnregisterStepnumberLinks(WrappedPosition startOffset, WrappedPosition endOffset) {
    if (startOffset.greater(endOffset)) {
      throw new IllegalArgumentException("StartOffSet is greater than EndOffset - Make sure not to set the length as endOffset");
    }

    WrappedDocument doc = getWrappedDocument();

    for (WrappedPosition currentOffset = startOffset; currentOffset.less(endOffset); ) { // The missing currentOffset++ is intended
      WrappedPosition currentEndOffset = getEndOffsetFromPosition(currentOffset);
      int length = currentEndOffset.distance(currentOffset);
      WrappedElement element = doc.getCharacterElement(currentOffset);

      if (stepnumberLinkStyleSet(element)) {
        String stepnumberLinkID = getStepnumberLinkIDFromElement(currentOffset, currentEndOffset);
        if (!StepnumberLink.isStepnumberLinkDefect(stepnumberLinkID)) {
          AbstractSchrittView step = editor().findStepByStepID(stepnumberLinkID);
          step.unregisterStepnumberLink(textArea);
          editor().addEdit(new UndoableStepnumberLinkRemoved(step, textArea));
        }
      }

      currentOffset = currentOffset.inc(length); // Skip already processed positions
    }

    doc.remove(startOffset, endOffset.distance(startOffset));
  }

  private boolean stepnumberLinkChangedStyleSetAt(WrappedPosition position) {
    WrappedDocument doc = getWrappedDocument();
    return stepnumberLinkChangedStyleSet(doc.getCharacterElement(position));
  }

  private boolean elementIsChangedButNotMarkedAsDeleted(WrappedElement element) {
    return (elementHatAenderungshintergrund(element) || stepnumberLinkChangedStyleSet(element))
      && !elementHatDurchgestrichenenText(element);
  }

  public void markSelectedTextAsDeletedInModificationMode() {
    if (!isTrackingChanges()) {
      return;
    }
    int selectionStart = getSelectionStart();
    int selectionEnd = getSelectionEnd();
    if (selectionStart == selectionEnd) {
      return;
    }
    deleteOrMarkRangeAndMoveCaretBehind(selectionStart, selectionEnd);
    textArea.ensureChangeInputAttributes();
  }

}
