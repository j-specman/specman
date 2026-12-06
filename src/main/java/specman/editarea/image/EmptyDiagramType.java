package specman.editarea.image;

/** One of the kinds of diagram which the dialog for the source file can start empty with: the word its source begins
 * with, and the key of the message which names it in the menu of the button for an empty diagram. */
public class EmptyDiagramType {
  public final String keyword;
  public final String labelKey;

  public EmptyDiagramType(String keyword, String labelKey) {
    this.keyword = keyword;
    this.labelKey = labelKey;
  }
}
