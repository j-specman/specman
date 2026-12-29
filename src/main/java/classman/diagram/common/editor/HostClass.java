package classman.diagram.common.editor;

/** A class which the host keeps outside of the diagram, in a model, so that a diagram can refer to it by its ID. */
public class HostClass {
  private final String id;
  private final String name;

  public HostClass(String id, String name) {
    this.id = id;
    this.name = name;
  }

  public String id() {
    return id;
  }

  public String name() {
    return name;
  }

  @Override
  public String toString() {
    return name;
  }
}
