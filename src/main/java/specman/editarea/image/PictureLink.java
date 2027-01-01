package specman.editarea.image;

/** What a link in a picture leads to: a diagram, by its ID and its name. */
public final class PictureLink {
  private final String diagramId;
  private final String diagramName;

  /** @param diagramName null if the link doesn't tell it */
  public PictureLink(String diagramId, String diagramName) {
    this.diagramId = diagramId;
    this.diagramName = diagramName;
  }

  public String diagramId() { return diagramId; }

  /** @return null if the link doesn't tell it */
  public String diagramName() { return diagramName; }
}
