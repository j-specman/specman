package specman.link.classman;

import specman.link.AliasPanel;
import specman.link.LinkLocation;

import java.io.File;
import java.io.Serial;
import java.util.List;
import java.util.function.Consumer;

/** Asks how the link names the file when the user links a Classman diagram. The link shown is the one the model gets,
 * with the ID and the name of the diagram if it has them. There is no link without a file, as a diagram is always in
 * another file than the document.
 * <p>
 * For a diagram in a model file, which has many diagrams, the dialog also asks which one is meant, and the link shown
 * follows the choice. */
public class ClassmanLinkAliasPanel extends AliasPanel {
  @Serial
  private static final long serialVersionUID = 1L;

  /** For a file which has one diagram.
   * @param diagramId the ID of the diagram in the file, null if it has none
   * @param diagramName the name of the diagram in the file, null if it has none
   * @param relativeLocation the path of the file relative to the directory of the document, null if there is none, e.g.
   *                         because the document hasn't been saved yet */
  public ClassmanLinkAliasPanel(File file, String diagramId, String diagramName, LinkLocation relativeLocation,
                                Consumer<LinkLocation> locationAccepted) {
    super(file, "dialog.classman.alias.title", "dialog.classman.alias.description",
      location -> ClassmanLink.of(location, diagramId, diagramName), relativeLocation, false, locationAccepted);
  }

  /** For a model file: The user has to choose one of its diagrams before the dialog can be confirmed.
   * @param diagrams the diagrams of the model
   * @param choiceAccepted called with how the file is named and which diagram is meant, when the user confirms */
  public ClassmanLinkAliasPanel(File file, List<ClassmanDiagramEntry> diagrams, LinkLocation relativeLocation,
                                Consumer<ClassmanLinkChoice> choiceAccepted) {
    this(file, new ClassmanDiagramChooser(diagrams), relativeLocation, choiceAccepted);
  }

  private ClassmanLinkAliasPanel(File file, ClassmanDiagramChooser chooser, LinkLocation relativeLocation,
                                 Consumer<ClassmanLinkChoice> choiceAccepted) {
    super(file, "dialog.classman.alias.title", "dialog.classman.alias.model.description",
      location -> ClassmanLink.of(location, idOf(chooser), nameOf(chooser)), relativeLocation, false,
      location -> choiceAccepted.accept(new ClassmanLinkChoice(location, idOf(chooser), nameOf(chooser))), chooser);
  }

  private static String idOf(ClassmanDiagramChooser chooser) {
    return chooser.selected() == null ? null : chooser.selected().id();
  }

  private static String nameOf(ClassmanDiagramChooser chooser) {
    return chooser.selected() == null ? null : chooser.selected().name();
  }
}
