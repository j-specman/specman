package classman.diagram.common.model.v001.change;

/** Accepts, rejects and renames the change marks, change(...) and was(...), in the source text of a diagram. The form
 * of diagram says how its model is resolved and renamed. */
public abstract class AbstractSourceMarks_V001<M> {
  private final AbstractSourceRewriter_V001<M> rewriter;

  protected AbstractSourceMarks_V001(AbstractSourceRewriter_V001<M> rewriter) {
    this.rewriter = rewriter;
  }

  protected abstract void accept(M model, String changeSet);

  protected abstract void reject(M model, String changeSet);

  protected abstract void rename(M model, String from, String to);

  /** @return the source with the marks of the change set accepted, the given source itself if there is nothing to accept */
  public String accepted(String source, String changeSet) {
    return rewriter.rewritten(source, model -> accept(model, changeSet));
  }

  /** @return the source with the marks of the change set rejected, the given source itself if there is nothing to reject */
  public String rejected(String source, String changeSet) {
    return rewriter.rewritten(source, model -> reject(model, changeSet));
  }

  /** @return the source with the marks of one change set given to another, the given source itself if there are none */
  public String renamed(String source, String from, String to) {
    return rewriter.rewritten(source, model -> rename(model, from, to));
  }
}
