package classman.app;

import java.util.List;
import java.util.Objects;

/** One choice of the combo box for the auto-save interval. */
final class AutoSaveOption {
  static final List<AutoSaveOption> ALL = List.of(
    new AutoSaveOption(null, AppTexts.AUTOSAVE_OFF),
    new AutoSaveOption(5, AppTexts.AUTOSAVE_5_SECONDS),
    new AutoSaveOption(60, AppTexts.AUTOSAVE_1_MINUTE),
    new AutoSaveOption(900, AppTexts.AUTOSAVE_15_MINUTES));

  /** The seconds between two writes, null for never. */
  final Integer seconds;
  private final String label;

  private AutoSaveOption(Integer seconds, String label) {
    this.seconds = seconds;
    this.label = label;
  }

  /** @return the choice for the interval, "off" for an interval which is not offered */
  static AutoSaveOption of(Integer seconds) {
    return ALL.stream().filter(option -> Objects.equals(option.seconds, seconds)).findFirst().orElse(ALL.get(0));
  }

  @Override
  public String toString() {
    return label;
  }
}
