package classman.app;

/** One choice of the combo box for the auto-save interval. */
final class AutoSaveOption {
  /** The seconds between two writes, null for never. */
  final Integer seconds;
  private final String label;

  AutoSaveOption(Integer seconds, String label) {
    this.seconds = seconds;
    this.label = label;
  }

  @Override
  public String toString() {
    return label;
  }
}
