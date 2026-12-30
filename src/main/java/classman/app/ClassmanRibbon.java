package classman.app;

import common.changes.ChangeSetPalette;
import common.toolbar.RibbonToolBar;
import common.toolbar.ToolbarGroup;

import javax.swing.JButton;
import javax.swing.JToggleButton;

/** The ribbon bar of the main window, with the groups File, Edit and Changes like the ribbon bar of Specman. */
class ClassmanRibbon extends RibbonToolBar {
  private final JButton saveButton = new JButton(AppTexts.SAVE);
  private final JButton undoButton = new JButton(AppTexts.UNDO);
  private final JButton redoButton = new JButton(AppTexts.REDO);
  private final JToggleButton trackButton = new JToggleButton(AppTexts.TRACK_CHANGES);
  private final ChangeSetChooser changeSetChooser;
  private final ChangeModeActions changes;

  /**
   * @param files what the user can do with the file of the model
   * @param changes what the user can do with the tracking of changes
   * @param undoAction is run when the user wants to take back the last step
   * @param redoAction is run when the user wants to do the step again which was taken back
   */
  ClassmanRibbon(FileActions files, ChangeModeActions changes, Runnable undoAction, Runnable redoAction) {
    this.changes = changes;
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

    changeSetChooser = new ChangeSetChooser(changes::choose);
    trackButton.setToolTipText(AppTexts.TRACK_CHANGES_TIP);
    trackButton.addActionListener(e -> changes.track(trackButton.isSelected()));
    JButton acceptButton = new JButton(AppTexts.ACCEPT_CHANGES);
    acceptButton.setToolTipText(AppTexts.ACCEPT_CHANGES_TIP);
    acceptButton.addActionListener(e -> changes.accept());
    JButton rejectButton = new JButton(AppTexts.REJECT_CHANGES);
    rejectButton.setToolTipText(AppTexts.REJECT_CHANGES_TIP);
    rejectButton.addActionListener(e -> changes.reject());
    ToolbarGroup changeGroup = new ToolbarGroup(AppTexts.GROUP_CHANGES);
    changeGroup.addControl(changeSetChooser);
    changeGroup.nextRow();
    changeGroup.addControl(trackButton);
    changeGroup.addControl(acceptButton);
    changeGroup.addControl(rejectButton);
    addGroup(changeGroup);
    changeSetChooser.show(ChangeSetPalette.DEFAULT_NAME);
  }

  void showUndoState(boolean canUndo, boolean canRedo) {
    undoButton.setEnabled(canUndo);
    redoButton.setEnabled(canRedo);
  }

  /** Shows whether changes are tracked and which change set is chosen, as the model says. */
  void showChangeState() {
    trackButton.setSelected(changes.isTracking());
    changeSetChooser.show(changes.changeSet());
  }
}
