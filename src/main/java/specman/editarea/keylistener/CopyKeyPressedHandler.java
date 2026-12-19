package specman.editarea.keylistener;

import specman.clipboard.SpecmanTextTransferable;
import specman.editarea.TextEditArea;
import specman.model.v002.TextEditAreaModel_V002;
import specman.undo.manager.UndoRecording;

import static specman.Specman.editor;

import javax.swing.TransferHandler;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;

public class CopyKeyPressedHandler extends AbstractKeyEventHandler {

  public CopyKeyPressedHandler(TextEditArea textArea) {
    this(textArea, null);
  }

  public CopyKeyPressedHandler(TextEditArea textArea, KeyEvent event) {
    super(textArea, event);
  }

  public void handle() {
    if (textArea.getSelectedText() == null || textArea.getSelectedText().isEmpty()) {
      return;
    }
    Clipboard clipboard = editor().clipboard();
    Transferable original = createOriginalJEditorPaneTransferable();
    TextEditAreaModel_V002 content = buildSelectionModel();
    clipboard.setContents(new SpecmanTextTransferable(content, original), null);
    consumeEvent();
  }

  /** JEditorPane's copy action produces a multi-flavor transferable (HTML, RTF, plain text etc.)
   * that external apps like Word need for formatted paste. We trigger it against a temporary
   * clipboard to capture that transferable, then wrap it with our Specman flavor on top —
   * external apps delegate transparently, Specman paste gets the Specman flavor. */
  private Transferable createOriginalJEditorPaneTransferable() {
    Clipboard tempClipboard = new Clipboard("specman-copy-temp");
    textArea.getTransferHandler().exportToClipboard(textArea, tempClipboard, TransferHandler.COPY);
    return tempClipboard.getContents(null);
  }

  /** Builds the clipboard model for the selected text. Uses {@code dec()} on the selection
   * end because {@link TextEditArea#copySection} treats toPosition as inclusive, whereas
   * JTextComponent's {@code getSelectionEnd()} is exclusive. */
  private TextEditAreaModel_V002 buildSelectionModel() {
    try (UndoRecording ur = editor().pauseUndo()) {
      return textArea.copySection(
          getWrappedSelectionStart(), getWrappedSelectionEnd().dec()).getTextWithMarkups(true);
    }
  }
}
