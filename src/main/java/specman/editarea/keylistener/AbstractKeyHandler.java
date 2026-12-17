package specman.editarea.keylistener;

import specman.editarea.TextEditArea;
import specman.editarea.TextEditAreaAccessMixin;
import specman.editarea.document.WrappedPosition;
import specman.view.AbstractSchrittView;

import javax.swing.text.MutableAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.StyledEditorKit;
import java.awt.event.KeyEvent;

import static specman.ChangeSet.changeset;
import static specman.Specman.editor;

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
    getWrappedDocument().setCharacterAttributes(deleteStart, deleteLength, deleteStyle, false);
  }

  /**
   * To be called before text is inserted over a possibly selected text. In change mode the selection is replaced
   * like on the Delete key: Original text is marked as deleted, added text is removed for real. This must happen
   * before the insertion: Swing removes a selection by itself too, but then the caret moves and resets the input
   * attributes, so the inserted text would lose its change style.
   * The inserted text is supposed to get the change style afterwards.
   */
  protected void prepareInsertionOverSelection(KeyEvent event) {
    if (!isTrackingChanges()) {
      return;
    }
    if (getSelectionStart() != getSelectionEnd()) {
      new DeleteKeyPressedHandler(textArea, event).handleTextDeletion();
    }
    aenderungsStilSetzenWennNochNichtVorhanden();
  }

  public void aenderungsStilSetzenWennNochNichtVorhanden() {
    // Durch die folgende If-Abfrage verhindert man, dass die als geändert
    // markierten Buchstaben alle einzelne Elements werden.
    // Wenn an der aktuellen Position schon gelbe Hintegrundfarbe
    // eingestellt ist, dann Ändern wir den aktuellen Style gar nicht mehr.
    if (!aenderungsStilGesetzt() && !stepnumberLinkNormalStyleSetAt(getWrappedCaretPosition())) {
      StyledEditorKit k = getEditorKit();
      MutableAttributeSet inputAttributes = k.getInputAttributes();
      StyleConstants.setStrikeThrough(inputAttributes, false); // Falls noch Gelöscht-Stil herrschte
      inputAttributes.addAttributes(changeset().textBackground());
    }
  }

  public void markSelectedTextAsDeletedInModificationMode() {
    if (!editor().aenderungenVerfolgen()) {
      return;
    }
    AbstractSchrittView textOwner = editor().findeSchritt(textArea);
    if (textOwner == null || !isEditable()) {
      return;
    }
    WrappedPosition selectionStart = getWrappedSelectionStart();
    WrappedPosition selectionEnd = getWrappedSelectionEnd();
    if (selectionStart.equals(selectionEnd)) {
      return;
    }
    if (stepnumberLinkNormalStyleSetAt(selectionStart)) {
      markRangeAsDeleted(selectionStart, selectionEnd.distance(selectionStart), changeset().getDeletedStepnumberLinkStyle());
    }
    else {
      markRangeAsDeleted(selectionStart, selectionEnd.distance(selectionStart), changeset().getDeletedStyle());
    }
    setSelectionStart(selectionEnd.unwrap());
    StyledEditorKit k = getEditorKit();
    MutableAttributeSet inputAttributes = k.getInputAttributes();
    StyleConstants.setStrikeThrough(inputAttributes, false);
  }

}
