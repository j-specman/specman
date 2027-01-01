package classman.diagram.classdiagram.render;

import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.render.shape.ShapeLayouter;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.ProblemScene;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.AwtTextMeasurer;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParseException;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramParser_V001;

/** The way a host application gets the picture of a class diagram from its source text. What only the host knows,
 * the colors of its change sets, what the stereotypes look like which the diagram refers to, and the words of its
 * language, is given to the constructor. */
public final class DiagramRenderer {
  private final ChangeColors changeColors;
  private final StereotypeResolver stereotypes;
  private final String problemTitle;
  private final LinkTargets targets;

  /** @param stereotypes tells what the stereotypes look like which refer to a configuration of the host
   * @param problemTitle headline of the picture shown instead of a diagram which can't be drawn */
  public DiagramRenderer(ChangeColors changeColors, StereotypeResolver stereotypes, String problemTitle) {
    this(changeColors, stereotypes, problemTitle, LinkTargets.ANY);
  }

  private DiagramRenderer(ChangeColors changeColors, StereotypeResolver stereotypes, String problemTitle,
                          LinkTargets targets) {
    this.targets = targets;
    this.changeColors = changeColors;
    this.stereotypes = stereotypes;
    this.problemTitle = problemTitle;
  }

  /** @return a renderer which draws the problem icon for a link to a diagram which the targets do not know */
  public DiagramRenderer withLinkTargets(LinkTargets newTargets) {
    return new DiagramRenderer(changeColors, stereotypes, problemTitle, newTargets);
  }

  /** @return the scene of the diagram, or a picture of the problem if the source can't be drawn */
  public Scene render(String source) {
    try {
      return layout(new ClassDiagramParser_V001().parse(source));
    }
    catch (ClassDiagramParseException | IllegalArgumentException problem) {
      return new ProblemScene(new AwtTextMeasurer()).of(problemTitle, problem.getMessage());
    }
  }

  /** @param problem what is wrong with a source which the host found itself, before it knew the kind of the diagram
   * @return the picture to show instead of the diagram */
  public Scene problemScene(String problem) {
    return new ProblemScene(new AwtTextMeasurer()).of(problemTitle, problem);
  }

  /** @param link the link of a diagram whose file the host couldn't use
   * @param problem what is wrong, in the language of the user
   * @return the picture to show instead of the diagram */
  public Scene renderLinkPlaceholder(String link, String problem) {
    return new LinkPlaceholderScene(new AwtTextMeasurer()).of(link, problem);
  }

  /** @throws IllegalArgumentException if the model refers to a class, attribute or relation which it doesn't have */
  public ClassDiagramScene layout(ClassDiagramModel_V001 model) {
    return new ClassDiagramLayouter(new AwtTextMeasurer(), changeColors, stereotypes, targets).layout(model);
  }

  /** @return the picture of a diagram which has the box alone, for the preview of the style dialog */
  public Scene freeBoxPreview(AbstractShapeModel_V001 box) {
    ClassDiagramModel_V001 diagram = new ClassDiagramModel_V001(null);
    diagram.elements.add(box);
    return layout(diagram);
  }

  /** @return the height which the text of the free box needs at its width, the least the editor lets the box be made */
  public double minimumHeightOf(AbstractShapeModel_V001 box) {
    return new ShapeLayouter(new AwtTextMeasurer(), changeColors).minimumHeight(box);
  }

  /** @return what the host says about the configuration which the stereotype refers to, null if the stereotype is a
   * free text or the host doesn't know the configuration */
  public StereotypeLook stereotypeLookOf(String stereotype) {
    if (!StereotypeReference_V001.isReference(stereotype)) {
      return null;
    }
    return stereotypes.lookOf(StereotypeReference_V001.nameOf(stereotype));
  }

  /** @return the color of the frame around a selected element which the change set has marked, as #rrggbb, or null
   * if the usual selection color can be told from the color of the change set */
  public String selectionColorOf(String changeSet) {
    return changeColors.selectionColorOf(changeSet);
  }

  /** @return the colors of the change marks of the host's change sets */
  public ChangePalette changePalette() {
    return new ChangePalette(changeColors);
  }

  /** @return the strong variant of the color of the change set as #rrggbb, for marks */
  public String strongColorOf(String changeSet) {
    return new ChangePalette(changeColors).strong(changeSet);
  }

  /** @return the pale variant of the color of the change set as #rrggbb, for backgrounds */
  public String paleColorOf(String changeSet) {
    return new ChangePalette(changeColors).pale(changeSet);
  }
}
