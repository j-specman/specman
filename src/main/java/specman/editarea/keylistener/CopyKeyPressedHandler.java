package specman.editarea.keylistener;

import specman.clipboard.SpecmanTextTransferable;
import specman.editarea.TextEditArea;
import specman.model.v002.TextEditAreaModel_V002;
import specman.undo.manager.UndoRecording;

import static specman.Specman.editor;

import java.awt.Toolkit;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.Transferable;
import java.awt.event.KeyEvent;

class CopyKeyPressedHandler extends AbstractKeyEventHandler {

  CopyKeyPressedHandler(TextEditArea textArea, KeyEvent event) {
    super(textArea, event);
  }

  void handle() {
    if (textArea.getSelectedText() == null || textArea.getSelectedText().isEmpty()) {
      return;
    }
    Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
    Transferable original = createOriginalJEditorPaneTransferable(clipboard);
    TextEditAreaModel_V002 content = buildSelectionModel();
    clipboard.setContents(new SpecmanTextTransferable(content, original), null);
    event.consume();
  }

  /** JEditorPane's copy action produces a multi-flavor transferable (HTML, RTF, plain text etc.)
   * that external apps like Word need for formatted paste. We trigger it to capture that
   * transferable, then wrap it with our Specman flavor on top — external apps delegate
   * transparently, Specman paste gets the Specman flavor. */
  private Transferable createOriginalJEditorPaneTransferable(Clipboard clipboard) {
    textArea.copy();
    return clipboard.getContents(null);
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
