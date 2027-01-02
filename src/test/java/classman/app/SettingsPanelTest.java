package classman.app;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The form in which the user chooses the language, the auto-save and the auto-load. */
class SettingsPanelTest {
  private static final String NODE = "classman-settings-panel-test";

  private Preferences preferences;
  private WorkingCopySettings workingCopy;
  private AppLanguage language;

  @BeforeEach
  void setUp() {
    preferences = Preferences.userRoot().node(NODE);
    workingCopy = new WorkingCopySettings(preferences);
    language = new AppLanguage(preferences);
  }

  @AfterEach
  void tearDown() throws BackingStoreException {
    preferences.removeNode();
  }

  private SettingsPanel panel() {
    return new SettingsPanel(workingCopy, language);
  }

  /** Without a choice the form shows what Classman does by itself. */
  @Test
  void showsDefaults() {
    SettingsPanel panel = panel();

    assertEquals(AppLanguage.SYSTEM, ((LanguageOption) panel.languageChoice().getSelectedItem()).language);
    assertEquals(5, ((AutoSaveOption) panel.autoSaveChoice().getSelectedItem()).seconds);
    assertTrue(panel.autoLoadBox().isSelected());
  }

  /** What was chosen before is shown again. */
  @Test
  void showsWhatWasChosen() {
    language.save("de");
    workingCopy.setAutoSaveSeconds(null);
    workingCopy.setAutoLoad(false);

    SettingsPanel panel = panel();

    assertEquals("de", ((LanguageOption) panel.languageChoice().getSelectedItem()).language);
    assertNull(((AutoSaveOption) panel.autoSaveChoice().getSelectedItem()).seconds);
    assertFalse(panel.autoLoadBox().isSelected());
  }

  /** Nothing is kept until OK: a change in the form alone doesn't touch the settings. */
  @Test
  void changesWaitForApply() {
    SettingsPanel panel = panel();

    panel.languageChoice().setSelectedItem(LanguageOption.of("de"));
    panel.autoLoadBox().setSelected(false);

    assertEquals(AppLanguage.SYSTEM, language.saved());
    assertTrue(workingCopy.isAutoLoad());
  }

  /** Apply keeps all three choices and tells that the language changed. */
  @Test
  void applyKeepsChoices() {
    SettingsPanel panel = panel();
    panel.languageChoice().setSelectedItem(LanguageOption.of("de"));
    panel.autoSaveChoice().setSelectedItem(AutoSaveOption.of(60));
    panel.autoLoadBox().setSelected(false);

    boolean languageChanged = panel.apply();

    assertTrue(languageChanged);
    assertEquals("de", language.saved());
    assertEquals(60, workingCopy.autoSaveSeconds());
    assertFalse(workingCopy.isAutoLoad());
  }

  /** The restart is only needed when the language is another one. */
  @Test
  void sameLanguageNeedsNoRestart() {
    SettingsPanel panel = panel();
    panel.autoLoadBox().setSelected(false);

    assertFalse(panel.apply());
  }

  /** A choice made in the dialog shows up in the combo box of the ribbon bar. */
  @Test
  void ribbonComboFollowsSettings() {
    AutoSaveCombo combo = new AutoSaveCombo(workingCopy);

    workingCopy.setAutoSaveSeconds(900);

    assertEquals(AutoSaveOption.of(900), combo.getSelectedItem());
  }
}
