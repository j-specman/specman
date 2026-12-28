package classman.app;

import java.util.List;

/** What the user is told before something is deleted or changed which takes more with it than itself: a question, a line
 * which leads over to what goes too, and the groups of it. */
class DeletionWarning {
  private final String question;
  private final String lead;
  private final List<DeletionWarningGroup> groups;
  private final String confirmLabel;

  DeletionWarning(String question, List<DeletionWarningGroup> groups) {
    this(question, AppTexts.DELETION_ALSO, groups);
  }

  /** @param lead the line before the groups, which says what happens to them */
  DeletionWarning(String question, String lead, List<DeletionWarningGroup> groups) {
    this(question, lead, groups, AppTexts.DELETE);
  }

  /** @param confirmLabel the label of the button which goes ahead, which also names the window */
  DeletionWarning(String question, String lead, List<DeletionWarningGroup> groups, String confirmLabel) {
    this.question = question;
    this.lead = lead;
    this.groups = List.copyOf(groups);
    this.confirmLabel = confirmLabel;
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

  String confirmLabel() {
    return confirmLabel;
  }
}
