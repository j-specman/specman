package classman.app;

import common.graphics.SvgIcons;
import common.graphics.ToolbarIcons;
import common.toolbar.ComboBoxIcon;

import javax.swing.JComboBox;
import java.util.List;
import java.util.Objects;

/** The combo box of the ribbon bar which chooses how often the working copy of the model is written, with a clock in
 * front of the chosen interval, as in Specman. */
final class AutoSaveCombo extends JComboBox<AutoSaveOption> {
  private static final List<AutoSaveOption> OPTIONS = List.of(
    new AutoSaveOption(null, AppTexts.AUTOSAVE_OFF),
    new AutoSaveOption(5, AppTexts.AUTOSAVE_5_SECONDS),
    new AutoSaveOption(60, AppTexts.AUTOSAVE_1_MINUTE),
    new AutoSaveOption(900, AppTexts.AUTOSAVE_15_MINUTES));

  AutoSaveCombo(WorkingCopySettings settings) {
    OPTIONS.forEach(this::addItem);
    setToolTipText(AppTexts.AUTOSAVE_TIP);
    ComboBoxIcon.showWhenClosed(this, SvgIcons.read(ToolbarIcons.AUTO_SAVE, ToolbarIcons.SIZE_SMALL));
    OPTIONS.stream().filter(option -> Objects.equals(option.seconds, settings.autoSaveSeconds())).findFirst()
      .ifPresent(this::setSelectedItem);
    addActionListener(e -> settings.setAutoSaveSeconds(((AutoSaveOption) getSelectedItem()).seconds));
  }
}
