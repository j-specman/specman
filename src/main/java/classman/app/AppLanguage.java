package classman.app;

import java.util.Locale;
import java.util.prefs.Preferences;

/**
 * The language which the user chose for the application: {@link #SYSTEM} for the language of the computer, or the
 * code of a language like {@code de}. The choice is kept in the preferences of the user and applied once when the
 * application starts, so a change takes effect with the next start.
 */
public final class AppLanguage {
  public static final String SYSTEM = "system";
  private static final String LANGUAGE_PREF = "language";

  private final Preferences preferences;

  AppLanguage(Preferences preferences) {
    this.preferences = preferences;
  }

  /** @return the language as the user chose it last time, {@link #SYSTEM} without a choice */
  String saved() {
    return preferences.get(LANGUAGE_PREF, SYSTEM);
  }

  void save(String language) {
    preferences.put(LANGUAGE_PREF, language);
  }

  /** Makes the chosen language the default locale. Has to be called before the first window is made. */
  void apply() {
    String language = saved();
    if (!SYSTEM.equals(language)) {
      Locale.setDefault(Locale.forLanguageTag(language));
    }
  }

  /** Applies the language which the user chose, see {@link #apply()}. */
  public static void applySaved() {
    new AppLanguage(Preferences.userNodeForPackage(ClassmanFrame.class)).apply();
  }
}
