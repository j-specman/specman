package classman.diagram.common.editor;

import java.util.prefs.Preferences;

/** Whether the buttons of the palettes of the diagram editors show a text next to their icon, which the user chooses with
 * the button at the end of a palette. The choice is kept in the preferences of the user and is read when a palette is
 * made, so a palette which is open already doesn't follow a change made in another one. Text at first. */
public final class PaletteTextSetting {
  private static final String PREF_SHOW_TEXT = "paletteShowText";
  private static Preferences replacement;

  private PaletteTextSetting() {
  }

  /** @return whether the buttons of a new palette show their text */
  public static boolean isTextShown() {
    return node().getBoolean(PREF_SHOW_TEXT, true);
  }

  public static void setTextShown(boolean isShown) {
    node().putBoolean(PREF_SHOW_TEXT, isShown);
  }

  /** @param preferences where the choice is kept instead of the preferences of the user, for tests; null puts it back */
  public static void useNode(Preferences preferences) {
    replacement = preferences;
  }

  private static Preferences node() {
    return replacement != null ? replacement : Preferences.userNodeForPackage(PaletteTextSetting.class);
  }
}
