package specman.editarea.image;

import java.util.List;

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
    this.extensions = extensions.clone();
    this.filterMessageKey = filterMessageKey;
    this.chooseTitleKey = chooseTitleKey;
    this.importTitleKey = importTitleKey;
    this.emptyButtonKey = emptyButtonKey;
    this.emptyButtonTooltipKey = emptyButtonTooltipKey;
    this.linkable = linkable;
    this.emptyTypes = List.copyOf(emptyTypes);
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
