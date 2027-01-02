package headless;

import org.junit.platform.launcher.LauncherSession;
import org.junit.platform.launcher.LauncherSessionListener;

/** Makes the whole test run headless before the first test starts. Without it the result depends on the order of the
 * test classes: one which uses AWT before any other has asked for headless mode fixes the mode for the whole run, and
 * {@link HeadlessExtension} then refuses to run. Maven and the IDE order the classes differently. */
public class HeadlessTestSession implements LauncherSessionListener {
  @Override
  public void launcherSessionOpened(LauncherSession session) {
    System.setProperty("java.awt.headless", "true");
  }
}
