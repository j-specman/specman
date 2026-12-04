package specman.editarea.keylistener;

import specman.Specman;
import specman.editarea.TextEditArea;
import common.PlatformInput;
import static specman.Specman.editor;

import java.awt.event.KeyEvent;

public class RightKeyPressedHandler extends AbstractRemovalKeyPressedHandler {
  RightKeyPressedHandler(TextEditArea textArea, KeyEvent keyEvent) {
    super(textArea, keyEvent);
  }

  void handle() {
    if (PlatformInput.isMenuShortcutDown(event) && event.isAltDown()) {
      editor().scrollForwardInEditHistory();
      event.consume();
    }
    else if (skipToStepnumberLinkEnd()) {
      event.consume();
    }

  }

}
