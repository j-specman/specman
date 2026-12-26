package classman.model.live;

/**
 * A diagram of the model. Until the diagrams are edited together with the model it is the envelope with the source text
 * which the editors of the diagram forms read and write.
 */
public class Diagram_LIMO extends AbstractNode_LIMO {
  private final String kind;
  public final ModelProperty<String> source;

  Diagram_LIMO(ClassmanModel_LIMO model, String id, String kind, String name, String source) {
    super(model, id, name);
    this.kind = kind;
    this.source = new ModelProperty<>(this, "source", source);
  }

  /** @return the first word of the source, like classdiagram, which never changes */
  public String kind() {
    return kind;
  }
}
