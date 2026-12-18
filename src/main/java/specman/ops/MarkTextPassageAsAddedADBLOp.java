package specman.ops;

import specman.EditException;
import specman.editarea.TextEditArea;
import specman.editarea.markups.TextPassage;

import static specman.ChangeSet.changeset;

/** Marks a passage of a text as added by the current change set, after the fact. */
public class MarkTextPassageAsAddedADBLOp extends AbstractADBLSpecmanOp {

  private final TextEditArea text;
  private final TextPassage passage;

  public MarkTextPassageAsAddedADBLOp(SpecmanOpContext context, TextEditArea text, TextPassage passage) {
    super(context);
    this.text = text;
    this.passage = passage;
  }

  @Override
  void execute() throws EditException {
    text.markAsAddedUDBL(passage, changeset());
    diagrammAktualisieren(text);
  }
}
