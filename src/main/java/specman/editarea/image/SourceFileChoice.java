package specman.editarea.image;

import java.io.File;

/** What the user decided when asked for the source of a new diagram shown from its source: take the content of a file,
 * link the file, start with an empty diagram, or not create any diagram at all. */
public class SourceFileChoice {
  private static final SourceFileChoice CANCELLED = new SourceFileChoice(false, null, false, null);
  private static final SourceFileChoice EMPTY_DIAGRAM = new SourceFileChoice(true, null, false, null);

  private final boolean emptyDiagram;
  private final File file;
  private final boolean linked;
  private final String emptyDiagramKeyword;

  private SourceFileChoice(boolean emptyDiagram, File file, boolean linked, String emptyDiagramKeyword) {
    this.emptyDiagram = emptyDiagram;
    this.file = file;
    this.linked = linked;
    this.emptyDiagramKeyword = emptyDiagramKeyword;
  }

  public static SourceFileChoice cancelled() { return CANCELLED; }

  /** Start with an empty diagram of the usual kind of the dialog. */
  public static SourceFileChoice emptyDiagram() { return EMPTY_DIAGRAM; }

  /** Start with an empty diagram of the kind whose source begins with the keyword. */
  public static SourceFileChoice emptyDiagram(String keyword) { return new SourceFileChoice(true, null, false, keyword); }

  /** Take the content of the file. */
  public static SourceFileChoice file(File file) { return new SourceFileChoice(false, file, false, null); }

  /** Keep the content in the file, and link to it. */
  public static SourceFileChoice linkedFile(File file) { return new SourceFileChoice(false, file, true, null); }

  public boolean isCancelled() { return !emptyDiagram && file == null; }

  public boolean isEmptyDiagram() { return emptyDiagram; }

  /** @return the word the source of the empty diagram begins with, null if the user didn't choose a kind: the usual
   * one of the dialog is meant then */
  public String emptyDiagramKeyword() { return emptyDiagramKeyword; }

  /** @return true if the diagram is to link to the file instead of taking its content */
  public boolean isLinked() { return linked; }

  /** @return the file to take the source from, or to link, null if the user chose no file */
  public File file() { return file; }
}
