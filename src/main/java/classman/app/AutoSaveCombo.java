package classman.app;

import common.graphics.SvgIcons;
import common.graphics.ToolbarIcons;
import common.toolbar.ComboBoxIcon;

import javax.swing.JComboBox;

/** The combo box of the ribbon bar which chooses how often the working copy of the model is written, with a clock in
 * front of the chosen interval, as in Specman. It follows the choice when that is changed elsewhere, in the settings. */
final class AutoSaveCombo extends JComboBox<AutoSaveOption> {
  AutoSaveCombo(WorkingCopySettings settings) {
    AutoSaveOption.ALL.forEach(this::addItem);
    setToolTipText(AppTexts.AUTOSAVE_TIP);
    ComboBoxIcon.showWhenClosed(this, SvgIcons.read(ToolbarIcons.AUTO_SAVE, ToolbarIcons.SIZE_SMALL));
    setSelectedItem(AutoSaveOption.of(settings.autoSaveSeconds()));
    addActionListener(e -> settings.setAutoSaveSeconds(((AutoSaveOption) getSelectedItem()).seconds));
    settings.whenChanged(() -> setSelectedItem(AutoSaveOption.of(settings.autoSaveSeconds())));
  }
}
