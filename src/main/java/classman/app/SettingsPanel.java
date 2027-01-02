package classman.app;

import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SwingConstants;

/** The form of the settings dialog, laid out as the one of Specman: the language, how often the working copy is written,
 * and whether changes of it are loaded by themselves. What is shown is not kept before {@link #apply()}. */
final class SettingsPanel extends JPanel {
  private final JComboBox<LanguageOption> languageChoice = new JComboBox<>();
  private final JComboBox<AutoSaveOption> autoSaveChoice = new JComboBox<>();
  private final JCheckBox autoLoadBox = new JCheckBox();
  private final WorkingCopySettings workingCopy;
  private final AppLanguage language;

  SettingsPanel(WorkingCopySettings workingCopy, AppLanguage language) {
    super(new FormLayout("10px, right:default, 8px, fill:default:grow, 10px",
      "10px, pref, 4px, pref, 4px, pref, 10px"));
    this.workingCopy = workingCopy;
    this.language = language;
    LanguageOption.ALL.forEach(languageChoice::addItem);
    AutoSaveOption.ALL.forEach(autoSaveChoice::addItem);
    languageChoice.setSelectedItem(LanguageOption.of(language.saved()));
    autoSaveChoice.setSelectedItem(AutoSaveOption.of(workingCopy.autoSaveSeconds()));
    autoLoadBox.setSelected(workingCopy.isAutoLoad());
    add(new JLabel(AppTexts.SETTINGS_LANGUAGE, SwingConstants.TRAILING), CC.xy(2, 2));
    add(languageChoice, CC.xy(4, 2));
    add(new JLabel(AppTexts.SETTINGS_AUTOSAVE, SwingConstants.TRAILING), CC.xy(2, 4));
    add(autoSaveChoice, CC.xy(4, 4));
    add(new JLabel(AppTexts.SETTINGS_AUTOLOAD, SwingConstants.TRAILING), CC.xy(2, 6));
    add(autoLoadBox, CC.xy(4, 6));
  }

  JComboBox<LanguageOption> languageChoice() {
    return languageChoice;
  }

  JComboBox<AutoSaveOption> autoSaveChoice() {
    return autoSaveChoice;
  }

  JCheckBox autoLoadBox() {
    return autoLoadBox;
  }

  /** Keeps what is shown.
   * @return true if the language is another one now, which takes effect with the next start of the application */
  boolean apply() {
    String chosenLanguage = ((LanguageOption) languageChoice.getSelectedItem()).language;
    boolean isLanguageChanged = !chosenLanguage.equals(language.saved());
    language.save(chosenLanguage);
    workingCopy.setAutoSaveSeconds(((AutoSaveOption) autoSaveChoice.getSelectedItem()).seconds);
    workingCopy.setAutoLoad(autoLoadBox.isSelected());
    return isLanguageChanged;
  }
}
