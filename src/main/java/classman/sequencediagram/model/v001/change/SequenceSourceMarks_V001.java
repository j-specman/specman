package classman.sequencediagram.model.v001.change;

/** Accepts, rejects and renames the change marks, change(...) and was(...), in the source text of a sequence diagram. */
public class SequenceSourceMarks_V001 {
  private final SequenceSourceRewriter_V001 rewriter = new SequenceSourceRewriter_V001();
  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();
  private final SequenceChangeSetRenamer_V001 renamer = new SequenceChangeSetRenamer_V001();

  /** @return the source with the marks of the change set accepted, the given source itself if there is nothing to accept */
  public String accepted(String source, String changeSet) {
    return rewriter.rewritten(source, model -> resolver.accept(model, changeSet));
  }

  /** @return the source with the marks of the change set rejected, the given source itself if there is nothing to reject */
  public String rejected(String source, String changeSet) {
    return rewriter.rewritten(source, model -> resolver.reject(model, changeSet));
  }

  /** @return the source with the marks of one change set given to another, the given source itself if there are none */
  public String renamed(String source, String from, String to) {
    return rewriter.rewritten(source, model -> renamer.rename(model, from, to));
  }
}
