package classman.app;

import common.toolbar.RibbonToolBar;
import common.toolbar.ToolbarGroup;

import javax.swing.JButton;
import javax.swing.JToggleButton;

/** The ribbon bar of the main window, with the groups File, Edit and Changes like the ribbon bar of Specman. */
class ClassmanRibbon extends RibbonToolBar {
  private final JButton saveButton = new JButton(AppTexts.SAVE);
  private final JButton undoButton = new JButton(AppTexts.UNDO);
  private final JButton redoButton = new JButton(AppTexts.REDO);

  /**
   * @param openAction is run when the user wants to open a model file
   * @param saveAction is run when the user wants to write the model to its file
   * @param undoAction is run when the user wants to take back the last step
   * @param redoAction is run when the user wants to do the step again which was taken back
   */
  ClassmanRibbon(Runnable openAction, Runnable saveAction, Runnable undoAction, Runnable redoAction) {
    JButton openButton = new JButton(AppTexts.OPEN);
    openButton.addActionListener(e -> openAction.run());
    ToolbarGroup file = new ToolbarGroup(AppTexts.GROUP_FILE);
    file.addControl(openButton);
    saveButton.setEnabled(false);
    saveButton.addActionListener(e -> saveAction.run());
    file.addControl(saveButton);
    addGroup(file);

    undoButton.addActionListener(e -> undoAction.run());
    redoButton.addActionListener(e -> redoAction.run());
    showUndoState(false, false);
    ToolbarGroup edit = new ToolbarGroup(AppTexts.GROUP_EDIT);
    edit.addControl(undoButton);
    edit.addControl(redoButton);
    addGroup(edit);

    JToggleButton changeMode = new JToggleButton(AppTexts.CHANGE_MODE);
    changeMode.setEnabled(false);
    ToolbarGroup changes = new ToolbarGroup(AppTexts.GROUP_CHANGES);
    changes.addControl(changeMode);
    addGroup(changes);
  }

  void showCanSave(boolean canSave) {
    saveButton.setEnabled(canSave);
  }

  void showUndoState(boolean canUndo, boolean canRedo) {
    undoButton.setEnabled(canUndo);
    redoButton.setEnabled(canRedo);
  }
}
