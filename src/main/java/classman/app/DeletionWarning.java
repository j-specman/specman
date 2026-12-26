package classman.app;

import java.util.List;

/** What the user is told before something is deleted which takes more with it than itself: a question, and the groups
 * of what goes too. */
class DeletionWarning {
  private final String question;
  private final List<DeletionWarningGroup> groups;

  DeletionWarning(String question, List<DeletionWarningGroup> groups) {
    this.question = question;
    this.groups = List.copyOf(groups);
  }

  String question() {
    return question;
  }

  List<DeletionWarningGroup> groups() {
    return groups;
  }
}
