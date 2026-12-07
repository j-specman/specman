package common;

import java.util.Locale;

/**
 * Holds the active {@link UiInputConventions} singleton detected from {@code os.name}.
 */
final class UiInputConventionsHolder {
  private static final UiInputConventions MAC = new MacUiInputConventions();
  private static final UiInputConventions DEFAULT = new DefaultUiInputConventions();

  private static volatile UiInputConventions current = detect();

  private UiInputConventionsHolder() {}

  static UiInputConventions current() {
    return current;
  }

  static void reinitialize() {
    current = detect();
  }

  private static UiInputConventions detect() {
    boolean mac = System.getProperty("os.name", "").toLowerCase(Locale.ROOT).contains("mac");
    return mac ? MAC : DEFAULT;
  }
}
