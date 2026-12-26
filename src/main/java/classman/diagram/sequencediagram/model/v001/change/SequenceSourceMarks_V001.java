package classman.diagram.sequencediagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractSourceMarks_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;

/** Accepts, rejects and renames the change marks, change(...) and was(...), in the source text of a sequence diagram. */
public class SequenceSourceMarks_V001 extends AbstractSourceMarks_V001<SequenceDiagramModel_V001> {
  private final SequenceChangeResolver_V001 resolver = new SequenceChangeResolver_V001();
  private final SequenceChangeSetRenamer_V001 renamer = new SequenceChangeSetRenamer_V001();

  public SequenceSourceMarks_V001() {
    super(new SequenceSourceRewriter_V001());
  }

  @Override
  protected void accept(SequenceDiagramModel_V001 model, String changeSet) {
    resolver.accept(model, changeSet);
  }

  @Override
  protected void reject(SequenceDiagramModel_V001 model, String changeSet) {
    resolver.reject(model, changeSet);
  }

  @Override
  protected void rename(SequenceDiagramModel_V001 model, String from, String to) {
    renamer.rename(model, from, to);
  }
}
