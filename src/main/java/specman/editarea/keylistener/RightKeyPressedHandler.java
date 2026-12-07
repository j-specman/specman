package specman.editarea.keylistener;

import specman.Specman;
import specman.editarea.TextEditArea;
import common.UiInputConventions;
import static specman.Specman.editor;

import java.awt.event.KeyEvent;

public class RightKeyPressedHandler extends AbstractRemovalKeyPressedHandler {
  RightKeyPressedHandler(TextEditArea textArea, KeyEvent keyEvent) {
    super(textArea, keyEvent);
  }

  void handle() {
    if (UiInputConventions.current().isMenuShortcutDown(event) && event.isAltDown()) {
      editor().scrollForwardInEditHistory();
      event.consume();
    }
    else if (skipToStepnumberLinkEnd()) {
      event.consume();
    }

  }

}
