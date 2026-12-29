package classman.app;

import java.util.ArrayList;
import java.util.List;

/** One kind of what goes with a deletion, like the relations, as a heading with the number of them and a line for each,
 * of which only the first ones are listed. */
class DeletionWarningGroup {
  static final int MAX_LINES = 8;

  private final String title;
  private final List<String> lines;

  DeletionWarningGroup(String title, List<String> lines) {
    this.title = title;
    this.lines = List.copyOf(lines);
  }

  /** @return the heading without the number of entries */
  String title() {
    return title;
  }

  /** @return all lines, however many */
  List<String> lines() {
    return lines;
  }

  /** @return the heading with the number of entries, like "Relations (2)" */
  String heading() {
    return AppTexts.deletionHeading(title, lines.size());
  }

  /** @return the lines to show: the first ones, and a last line which says how many are left out */
  List<String> shownLines() {
    if (lines.size() <= MAX_LINES) {
      return lines;
    }
    List<String> shown = new ArrayList<>(lines.subList(0, MAX_LINES));
    shown.add(AppTexts.deletionMore(lines.size() - MAX_LINES));
    return shown;
  }
}
