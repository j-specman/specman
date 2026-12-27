package specman.link.classman;

import specman.link.LinkLocation;

/** What the user decided when linking a diagram of a model file: how the link names the file, and which diagram of the
 * model it means. */
public final class ClassmanLinkChoice {
  private final LinkLocation location;
  private final String diagramId;
  private final String diagramName;

  public ClassmanLinkChoice(LinkLocation location, String diagramId, String diagramName) {
    this.location = location;
    this.diagramId = diagramId;
    this.diagramName = diagramName;
  }

  public LinkLocation location() { return location; }

  public String diagramId() { return diagramId; }

  public String diagramName() { return diagramName; }
}
