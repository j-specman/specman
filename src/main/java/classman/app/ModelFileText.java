package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.io.LiveModelSaver;

/** The text of a model file as the application writes it. The class and sequence diagrams carry what the model says about
 * what they show, so that a diagram in the file explains itself, whatever the model has been through since it was stored. */
public final class ModelFileText {
  private ModelFileText() {
  }

  public static String of(ClassmanModel_LIMO model) {
    return LiveModelSaver.saveText(model, new DiagramProjections(model)::textOf);
  }

  /** @return the text which the file gets for the diagram: the source as it is stored, for a class or sequence diagram as
   * the model says it */
  public static String diagramTextOf(ClassmanModel_LIMO model, Diagram_LIMO diagram) {
    return new DiagramProjections(model).textOf(diagram);
  }
}
