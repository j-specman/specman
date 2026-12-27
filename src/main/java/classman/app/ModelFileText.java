package classman.app;

import classman.diagram.kind.ClassDiagramKind;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.io.LiveModelSaver;

/** The text of a model file as the application writes it. The class diagrams carry what the model says about their
 * classes, so that a diagram in the file explains itself, whatever the model has been through since it was stored. */
public final class ModelFileText {
  private ModelFileText() {
  }

  public static String of(ClassmanModel_LIMO model) {
    ClassDiagramProjection projection = new ClassDiagramProjection(model);
    return LiveModelSaver.saveText(model, diagram -> textOf(projection, diagram));
  }

  /** @return the text which the file gets for the diagram: the source as it is stored, for a class diagram as the model
   * says it */
  public static String diagramTextOf(ClassmanModel_LIMO model, Diagram_LIMO diagram) {
    return textOf(new ClassDiagramProjection(model), diagram);
  }

  private static String textOf(ClassDiagramProjection projection, Diagram_LIMO diagram) {
    return diagram.kind().equals(ClassDiagramKind.KEYWORD)
      ? projection.project(diagram.source.get())
      : diagram.source.get();
  }
}
