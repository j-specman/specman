package specman.editarea.keylistener;

import specman.editarea.TextEditArea;
import specman.undo.manager.UndoRecording;

import java.awt.event.KeyEvent;

import static specman.Specman.editor;

public class CutKeyPressedHandler extends CopyKeyPressedHandler {

  public CutKeyPressedHandler(TextEditArea textArea) {
    this(textArea, null);
  }

  public CutKeyPressedHandler(TextEditArea textArea, KeyEvent event) {
    super(textArea, event);
  }

  @Override
  public void handle() {
    if (textArea.getSelectedText() == null || textArea.getSelectedText().isEmpty()) {
      return;
    }
    try (UndoRecording ur = editor().composeUndo()) {
      super.handle();
      if (isTrackingChanges()) {
        markSelectedTextAsDeletedInModificationMode();
      }
      else {
        textArea.replaceSelection("");
      }
    }
  }
}
