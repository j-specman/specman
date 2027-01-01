package classman.app;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Locale;
import java.util.prefs.BackingStoreException;
import java.util.prefs.Preferences;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The language which the user chose for the application. */
class AppLanguageTest {
  private static final String NODE = "classman-app-language-test";

  private Preferences preferences;
  private Locale systemLocale;

  @BeforeEach
  void setUp() {
    preferences = Preferences.userRoot().node(NODE);
    systemLocale = Locale.getDefault();
  }

  @AfterEach
  void tearDown() throws BackingStoreException {
    Locale.setDefault(systemLocale);
    preferences.removeNode();
  }

  /** Without a choice the language of the computer is used. */
  @Test
  void systemByDefault() {
    assertEquals(AppLanguage.SYSTEM, new AppLanguage(preferences).saved());
  }

  /** The choice is still there in the next run. */
  @Test
  void choiceIsKept() {
    new AppLanguage(preferences).save("de");

    assertEquals("de", new AppLanguage(preferences).saved());
  }

  /** A chosen language becomes the default locale, so that also the texts of Swing itself follow it. */
  @Test
  void chosenLanguageBecomesDefaultLocale() {
    Locale.setDefault(Locale.ENGLISH);
    AppLanguage language = new AppLanguage(preferences);
    language.save("de");

    language.apply();

    assertEquals(Locale.GERMAN.getLanguage(), Locale.getDefault().getLanguage());
  }

  /** With the language of the computer the default locale stays as it is. */
  @Test
  void systemLeavesLocaleAlone() {
    Locale.setDefault(Locale.FRENCH);

    new AppLanguage(preferences).apply();

    assertEquals(Locale.FRENCH, Locale.getDefault());
  }
}
