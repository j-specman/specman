package classman.app;

import java.util.ArrayList;
import java.util.List;
import java.util.prefs.Preferences;

/**
 * What the user chose for the working copy of the model: how often it is written (or never), and whether what an agent
 * changes in it is loaded by itself. The choice is kept in the preferences of the user. Without a choice the working
 * copy is written every 5 seconds and loaded when it changes, which is what Classman did before there was a choice.
 */
final class WorkingCopySettings {
  private static final String AUTOSAVE_PREF = "autosave";
  private static final String AUTOLOAD_PREF = "autoload";
  private static final int DEFAULT_AUTOSAVE_SECONDS = 5;

  private final Preferences preferences;
  private final List<Runnable> listeners = new ArrayList<>();

  WorkingCopySettings(Preferences preferences) {
    this.preferences = preferences;
  }

  /** @return the seconds between two writes of the working copy, null if it is not written by itself */
  Integer autoSaveSeconds() {
    String saved = preferences.get(AUTOSAVE_PREF, String.valueOf(DEFAULT_AUTOSAVE_SECONDS));
    return saved.isEmpty() ? null : Integer.valueOf(saved);
  }

  void setAutoSaveSeconds(Integer seconds) {
    preferences.put(AUTOSAVE_PREF, seconds == null ? "" : seconds.toString());
    tellListeners();
  }

  boolean isAutoLoad() {
    return preferences.getBoolean(AUTOLOAD_PREF, true);
  }

  void setAutoLoad(boolean enabled) {
    preferences.putBoolean(AUTOLOAD_PREF, enabled);
    tellListeners();
  }

  /** @param listener is run after one of the choices has been changed */
  void whenChanged(Runnable listener) {
    listeners.add(listener);
  }

  private void tellListeners() {
    listeners.forEach(Runnable::run);
  }
}
