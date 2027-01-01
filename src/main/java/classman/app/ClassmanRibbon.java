package classman.app;

import common.changes.ChangeSetPalette;
import common.graphics.SvgIcons;
import common.graphics.ToolbarIcons;
import common.toolbar.RibbonToolBar;
import common.toolbar.ToolbarGroup;
import common.toolbar.ToolbarToggleButton;

import javax.swing.Action;
import javax.swing.Icon;
import javax.swing.JButton;
import java.awt.Insets;

/** The ribbon bar of the main window, in the look of the one of Specman: icon buttons in the groups File and Changes, each
 * group in one row. */
class ClassmanRibbon extends RibbonToolBar {
  private final ChangeSetChooser changeSetChooser;
  private final ChangeModeActions changes;

  /**
   * @param files what the user can do with the file of the model
   * @param changes what the user can do with the tracking of changes
   * @param actions the functions which the menu offers as well
   * @param settings what the user chose for the working copy of the model
   */
  ClassmanRibbon(FileActions files, ChangeModeActions changes, MainWindowActions actions, WorkingCopySettings settings) {
    this.changes = changes;
    ToolbarGroup file = new ToolbarGroup(AppTexts.GROUP_FILE);
    JButton save = new JButton();
    save.setIcon(SvgIcons.read(ToolbarIcons.FILE_SAVE, ToolbarIcons.SIZE_TOOLBAR));
    save.setMargin(new Insets(0, 0, 0, 0));
    save.setToolTipText(AppTexts.SAVE);
    save.addActionListener(e -> files.save.run());
    file.addControl(save);
    file.addControl(new AutoSaveCombo(settings));
    file.addControl(autoLoadToggle(settings));
    addGroup(file);

    changeSetChooser = new ChangeSetChooser(changes::choose);
    ToolbarGroup changeGroup = new ToolbarGroup(AppTexts.GROUP_CHANGES);
    changeGroup.addControl(changeSetChooser);
    // like the combo boxes, with a border, unlike the flat icon buttons
    changeSetChooser.putClientProperty("JButton.buttonType", null);
    changeGroup.addControl(new ToolbarToggleButton(actions.track));
    changeGroup.addControl(iconButton(actions.accept));
    changeGroup.addControl(iconButton(actions.reject));
    changeGroup.addControl(new MergeChangeSetsButton(changes));
    changeGroup.addControl(iconButton(actions.review));
    addGroup(changeGroup);
    changeSetChooser.show(ChangeSetPalette.DEFAULT_NAME);
  }

  private static ToolbarToggleButton autoLoadToggle(WorkingCopySettings settings) {
    ToolbarToggleButton toggle = new ToolbarToggleButton(ToolbarIcons.AUTO_LOAD, AppTexts.AUTOLOAD_TIP,
      ToolbarIcons.SIZE_TOOLBAR_COMPACT);
    toggle.setSelected(settings.isAutoLoad());
    toggle.addActionListener(e -> settings.setAutoLoad(toggle.isSelected()));
    settings.whenChanged(() -> toggle.setSelected(settings.isAutoLoad()));
    return toggle;
  }

  private static JButton iconButton(Action action) {
    JButton button = new JButton(action);
    button.setHideActionText(true);
    button.setIcon((Icon) action.getValue(Action.LARGE_ICON_KEY));
    button.setMargin(new Insets(0, 0, 0, 0));
    return button;
  }

  /** Shows which change set is chosen, as the model says. */
  void showChangeState() {
    changeSetChooser.show(changes.changeSet());
  }
}
