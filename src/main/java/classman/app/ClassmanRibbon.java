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
   * @param files what the user can do with the file of the model
   * @param undoAction is run when the user wants to take back the last step
   * @param redoAction is run when the user wants to do the step again which was taken back
   */
  ClassmanRibbon(FileActions files, Runnable undoAction, Runnable redoAction) {
    JButton newButton = new JButton(AppTexts.NEW_MODEL);
    newButton.addActionListener(e -> files.newModel.run());
    JButton openButton = new JButton(AppTexts.OPEN);
    openButton.addActionListener(e -> files.open.run());
    ToolbarGroup file = new ToolbarGroup(AppTexts.GROUP_FILE);
    file.addControl(newButton);
    file.addControl(openButton);
    saveButton.addActionListener(e -> files.save.run());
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

  void showUndoState(boolean canUndo, boolean canRedo) {
    undoButton.setEnabled(canUndo);
    redoButton.setEnabled(canRedo);
  }
}
