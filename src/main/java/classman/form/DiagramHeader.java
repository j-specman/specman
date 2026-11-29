package classman.form;

/** What identifies a diagram, whatever its form: the ID which links refer to, and the name which they tell. Either
 * one may be missing. */
public class DiagramHeader {
  public final String id;
  public final String name;

  public DiagramHeader(String id, String name) {
    this.id = id;
    this.name = name;
  }
}
