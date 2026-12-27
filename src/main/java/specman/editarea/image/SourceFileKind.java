package specman.editarea.image;

import java.io.File;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;

/** What the dialog to choose a source file says and filters for, which differs for the kinds of diagrams that are
 * shown from a source. The message keys are those of the dialog's title, the button to start without a file and
 * its tooltip. The filter is only a preselection, the user can still choose any file.
 * <p>
 * A kind whose diagrams can be linked offers the user to link the file instead of taking its content. */
public class SourceFileKind {
  public final String[] extensions;
  public final String filterMessageKey;
  public final String chooseTitleKey;
  public final String importTitleKey;
  public final String emptyButtonKey;
  public final String emptyButtonTooltipKey;
  private final boolean linkable;
  private final List<EmptyDiagramType> emptyTypes;
  private final String[] linkOnlyExtensions;
  private final String linkOnlyMessageKey;

  public SourceFileKind(String[] extensions, String filterMessageKey, String chooseTitleKey, String importTitleKey,
                        String emptyButtonKey, String emptyButtonTooltipKey) {
    this(extensions, filterMessageKey, chooseTitleKey, importTitleKey, emptyButtonKey, emptyButtonTooltipKey, false);
  }

  public SourceFileKind(String[] extensions, String filterMessageKey, String chooseTitleKey, String importTitleKey,
                        String emptyButtonKey, String emptyButtonTooltipKey, boolean linkable) {
    this(extensions, filterMessageKey, chooseTitleKey, importTitleKey, emptyButtonKey, emptyButtonTooltipKey, linkable,
      List.of());
  }

  /** @param emptyTypes the kinds of diagram the user can start empty with: with two or more the button for an empty
   *                    diagram opens a menu of them, otherwise it creates the diagram at once */
  public SourceFileKind(String[] extensions, String filterMessageKey, String chooseTitleKey, String importTitleKey,
                        String emptyButtonKey, String emptyButtonTooltipKey, boolean linkable,
                        List<EmptyDiagramType> emptyTypes) {
    this(extensions, filterMessageKey, chooseTitleKey, importTitleKey, emptyButtonKey, emptyButtonTooltipKey, linkable,
      emptyTypes, new String[0], null);
  }

  /** @param linkOnlyExtensions the extensions of files whose diagrams can only be linked, never taken: the dialog doesn't
   *                            let the user choose such a file for anything else
   * @param linkOnlyMessageKey the message key of the text which tells the user so, with the name of the file */
  public SourceFileKind(String[] extensions, String filterMessageKey, String chooseTitleKey, String importTitleKey,
                        String emptyButtonKey, String emptyButtonTooltipKey, boolean linkable,
                        List<EmptyDiagramType> emptyTypes, String[] linkOnlyExtensions, String linkOnlyMessageKey) {
    this.extensions = extensions.clone();
    this.filterMessageKey = filterMessageKey;
    this.chooseTitleKey = chooseTitleKey;
    this.importTitleKey = importTitleKey;
    this.emptyButtonKey = emptyButtonKey;
    this.emptyButtonTooltipKey = emptyButtonTooltipKey;
    this.linkable = linkable;
    this.emptyTypes = List.copyOf(emptyTypes);
    this.linkOnlyExtensions = linkOnlyExtensions.clone();
    this.linkOnlyMessageKey = linkOnlyMessageKey;
  }

  /** @return true if the file can only be linked, judging by its extension */
  public boolean isLinkOnly(File file) {
    String name = file.getName().toLowerCase(Locale.ROOT);
    return Arrays.stream(linkOnlyExtensions).anyMatch(extension -> name.endsWith("." + extension));
  }

  /** @return the message key of the text which tells that a file can only be linked, null if the kind has no such files */
  public String linkOnlyMessageKey() {
    return linkOnlyMessageKey;
  }

  /** @return the kinds of diagram the user can start empty with, none if the kind of this dialog has only one */
  public List<EmptyDiagramType> emptyTypes() {
    return emptyTypes;
  }

  /** @return true if diagrams of this kind can be linked to a file instead of containing the source */
  public boolean isLinkable() {
    return linkable;
  }
}
