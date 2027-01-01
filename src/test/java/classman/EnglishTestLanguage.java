package classman;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/** The tests of Classman run in English, whatever the language of the computer is, because they expect the English
 * texts of the application. A language given on the command line wins. */
public class EnglishTestLanguage implements LauncherSessionListener {
  @Override
  public void launcherSessionOpened(LauncherSession session) {
    if (System.getProperty("classman.language") == null) {
      System.setProperty("classman.language", "en");
    }
  }
}
