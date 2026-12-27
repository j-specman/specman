package net.atlanticbb.tantlinger.ui.text.actions;

import org.bushe.swing.action.ActionList;
import specman.editarea.TextEditArea;
import specman.editarea.keylistener.CopyKeyPressedHandler;
import specman.editarea.keylistener.CutKeyPressedHandler;
import specman.editarea.keylistener.PasteKeyPressedHandler;

import javax.swing.JEditorPane;
import java.awt.event.ActionEvent;

import static specman.Specman.editor;

/**
 * Replaces SHEF's default {@link CutAction}, {@link CopyAction}, and {@link PasteAction}
 * in the Edit menu with subclasses that delegate to Specman's clipboard and change-tracking
 * handlers when operating on a {@link TextEditArea}. Subclassing preserves {@code instanceof}
 * checks used by {@code ShefActionIconMapper}, {@code ShefIconInstaller}, and {@code ShefShortcutInstaller}.
 */
public final class SpecmanEditActionFactory {

  private SpecmanEditActionFactory() {
  }

  public static ActionList wrap(ActionList actions) {
    ActionList wrapped = new ActionList(actions.getId());
    for (Object action : actions) {
      if (action instanceof CutAction) {
        wrapped.add(new SpecmanCutAction());
      }
      else if (action instanceof CopyAction) {
        wrapped.add(new SpecmanCopyAction());
      }
      else if (action instanceof PasteAction) {
        wrapped.add(new SpecmanPasteAction());
      }
      else {
        wrapped.add(action);
      }
    }
    return wrapped;
  }

  private static final class SpecmanCutAction extends CutAction {
    @Override
    protected void doEdit(ActionEvent e, JEditorPane editor) {
      if (editor instanceof TextEditArea textArea) {
        new CutKeyPressedHandler(textArea).handle();
      }
      else {
        super.doEdit(e, editor);
      }
    }
  }

  private static final class SpecmanCopyAction extends CopyAction {
    @Override
    protected void doEdit(ActionEvent e, JEditorPane editor) {
      if (editor instanceof TextEditArea textArea) {
        new CopyKeyPressedHandler(textArea).handle();
      }
      else {
        super.doEdit(e, editor);
      }
    }
  }

  private static final class SpecmanPasteAction extends PasteAction {
    @Override
    public boolean shouldBeEnabled() {
      return true;
    }

    @Override
    public void execute(ActionEvent e) throws Exception {
      JEditorPane currentEditor = getCurrentEditor();
      if (currentEditor == null
          || (currentEditor instanceof TextEditArea && editor().getLastFocusedTextArea() == null)) {
        PasteKeyPressedHandler.pasteStepsIfInClipboard();
        return;
      }
      super.execute(e);
    }

    @Override
    protected void wysiwygEditPerformed(ActionEvent e, JEditorPane editor) {
      if (editor instanceof TextEditArea textArea) {
        new PasteKeyPressedHandler(textArea).handle();
      }
      else {
        super.wysiwygEditPerformed(e, editor);
      }
    }
  }
}
