package classman.app;

import common.toolbar.RibbonToolBar;
import common.toolbar.ToolbarGroup;

import javax.swing.JButton;
import javax.swing.JToggleButton;

/** The ribbon bar of the main window, with the groups File and Changes like the ribbon bar of Specman. */
class ClassmanRibbon extends RibbonToolBar {
  private final JButton saveButton = new JButton(AppTexts.SAVE);

  /** @param openAction is run when the user wants to open a model file */
  ClassmanRibbon(Runnable openAction) {
    JButton openButton = new JButton(AppTexts.OPEN);
    openButton.addActionListener(e -> openAction.run());
    ToolbarGroup file = new ToolbarGroup(AppTexts.GROUP_FILE);
    file.addControl(openButton);
    saveButton.setEnabled(false);
    file.addControl(saveButton);
    addGroup(file);

    JToggleButton changeMode = new JToggleButton(AppTexts.CHANGE_MODE);
    changeMode.setEnabled(false);
    ToolbarGroup changes = new ToolbarGroup(AppTexts.GROUP_CHANGES);
    changes.addControl(changeMode);
    addGroup(changes);
  }
}
