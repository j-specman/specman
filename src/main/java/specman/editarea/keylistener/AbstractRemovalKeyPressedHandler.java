package specman.editarea.keylistener;

import specman.editarea.TextEditArea;

import java.awt.event.KeyEvent;

abstract class AbstractRemovalKeyPressedHandler extends AbstractKeyEventHandler {
  protected AbstractRemovalKeyPressedHandler(TextEditArea textArea, KeyEvent event) {
    super(textArea, event);
  }
}
