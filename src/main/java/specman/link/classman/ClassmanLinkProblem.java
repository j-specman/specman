package specman.link.classman;

import static specman.i18n.Messages.i18n;

/** What keeps a Classman link from leading to a class diagram. */
public enum ClassmanLinkProblem {
  /** The detail is the text which isn't a link. */
  NOT_A_LINK("msg.classman.link.problem.not_a_link"),
  /** The detail is the alias. */
  ALIAS_UNKNOWN("msg.classman.link.problem.alias_unknown"),
  /** The detail is the path of the file. */
  WRONG_EXTENSION("msg.classman.link.problem.wrong_extension"),
  /** The detail is the path of the file. */
  FILE_MISSING("msg.classman.link.problem.file_missing"),
  /** The detail is what the system says about it. */
  UNREADABLE("msg.classman.link.problem.unreadable"),
  /** The link leads to a model file but has no diagram ID. The detail is the path of the file. */
  DIAGRAM_ID_MISSING("msg.classman.link.problem.diagram_id_missing"),
  /** The model file has no diagram with the ID of the link. The detail is the ID. */
  DIAGRAM_NOT_IN_MODEL("msg.classman.link.problem.diagram_not_in_model"),
  /** The model file has no profile, or it can't be read. The detail is what the parser says. */
  NOT_A_MODEL("msg.classman.link.problem.not_a_model"),
  /** The file was read, but its content is no class diagram. The detail is what the parser says. */
  NOT_A_DIAGRAM(null);

  private final String messageKey;

  ClassmanLinkProblem(String messageKey) {
    this.messageKey = messageKey;
  }

  /** @return true if the file is there but what the link wants of its content isn't: a diagram which the model doesn't
   * have, no ID in the link, or a model which can't be read */
  public boolean isAboutModelContent() {
    return this == DIAGRAM_ID_MISSING || this == DIAGRAM_NOT_IN_MODEL || this == NOT_A_MODEL;
  }

  /** @return the problem in the language of the user */
  public String describe(String detail) {
    return messageKey == null ? detail : i18n(messageKey, detail);
  }
}
