package classman.app;

import java.util.List;

/** What the user is told before something is deleted which takes more with it than itself: a question, a line which
 * leads over to what goes too, and the groups of it. */
class DeletionWarning {
  private final String question;
  private final String lead;
  private final List<DeletionWarningGroup> groups;

  DeletionWarning(String question, List<DeletionWarningGroup> groups) {
    this(question, AppTexts.DELETION_ALSO, groups);
  }

  /** @param lead the line before the groups, which says what happens to them */
  DeletionWarning(String question, String lead, List<DeletionWarningGroup> groups) {
    this.question = question;
    this.lead = lead;
    this.groups = List.copyOf(groups);
  }

  String question() {
    return question;
  }

  String lead() {
    return lead;
  }

  List<DeletionWarningGroup> groups() {
    return groups;
  }
}
