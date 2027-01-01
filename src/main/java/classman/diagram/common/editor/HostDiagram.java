package classman.diagram.common.editor;

/** A diagram which the host keeps outside of the diagram in which a link leads to it: the ID and the name, and the kind
 * of diagram as its keyword, like {@code classdiagram}. */
public class HostDiagram {
  private final String id;
  private final String name;
  private final String kind;

  public HostDiagram(String id, String name, String kind) {
    this.id = id;
    this.name = name;
    this.kind = kind;
  }

  public String id() {
    return id;
  }

  public String name() {
    return name;
  }

  public String kind() {
    return kind;
  }

  @Override
  public String toString() {
    return name;
  }
}
