package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.common.model.v001.change.AbstractSourceMarks_V001;

/** Accepts, rejects and renames the change marks, change(...) and was(...), in the source text of a Classman diagram. */
public class SourceMarks_V001 extends AbstractSourceMarks_V001<ClassDiagramModel_V001> {
  private final ChangeResolver_V001 resolver = new ChangeResolver_V001();
  private final ChangeSetRenamer_V001 renamer = new ChangeSetRenamer_V001();

  public SourceMarks_V001() {
    super(new SourceRewriter_V001());
  }

  @Override
  protected void accept(ClassDiagramModel_V001 model, String changeSet) {
    resolver.accept(model, changeSet);
  }

  @Override
  protected void reject(ClassDiagramModel_V001 model, String changeSet) {
    resolver.reject(model, changeSet);
  }

  @Override
  protected void rename(ClassDiagramModel_V001 model, String from, String to) {
    renamer.rename(model, from, to);
  }
}
