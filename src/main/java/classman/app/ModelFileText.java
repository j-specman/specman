package classman.app;

import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.io.LiveModelSaver;

/** The text of a model file as the application writes it. The class diagrams carry what the model says about their
 * classes, so that a diagram in the file explains itself, whatever the model has been through since it was stored. */
final class ModelFileText {
  private ModelFileText() {
  }

  static String of(ClassmanModel_LIMO model) {
    ClassDiagramProjection projection = new ClassDiagramProjection(model);
    return LiveModelSaver.saveText(model, diagram -> diagram.kind().equals(ClassDiagramKind.KEYWORD)
      ? projection.project(diagram.source.get())
      : diagram.source.get());
  }
}
