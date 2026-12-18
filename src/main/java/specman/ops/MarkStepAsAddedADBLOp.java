package specman.ops;

import specman.EditException;
import specman.view.AbstractSchrittView;

import static specman.ChangeSet.changeset;

/** Marks a step as added by the current change set, after the fact. Only the step itself is concerned, not the
 * steps inside it, see {@link AbstractSchrittView#markAsAddedUDBL}. */
public class MarkStepAsAddedADBLOp extends AbstractADBLSpecmanOp {

  private final AbstractSchrittView step;

  public MarkStepAsAddedADBLOp(SpecmanOpContext context, AbstractSchrittView step) {
    super(context);
    this.step = step;
  }

  @Override
  void execute() throws EditException {
    step.markAsAddedUDBL(changeset());
    diagrammAktualisieren(null);
  }
}
