package classman.diagram.sequencediagram.render;

import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.common.render.AwtTextMeasurer;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.ProblemScene;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.StereotypeRow;
import classman.diagram.common.render.shape.ShapeLayouter;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.diagram.sequencediagram.model.v001.io.SequenceDiagramParser_V001;

/** The way a host application gets the picture of a sequence diagram from its source text. What only the host knows,
 * the colors of its change sets and the words of its language, is given to the constructor. */
public final class SequenceDiagramRenderer {
  private final ChangeColors changeColors;
  private final String problemTitle;
  private final StereotypeResolver stereotypes;
  private final LinkTargets targets;

  /** A renderer for a host without configurations for stereotypes.
   * @param problemTitle headline of the picture shown instead of a diagram which can't be drawn */
  public SequenceDiagramRenderer(ChangeColors changeColors, String problemTitle) {
    this(changeColors, problemTitle, StereotypeResolver.NONE);
  }

  /** @param problemTitle headline of the picture shown instead of a diagram which can't be drawn
   * @param stereotypes tells what a stereotype looks like which refers to a configuration of the host */
  public SequenceDiagramRenderer(ChangeColors changeColors, String problemTitle, StereotypeResolver stereotypes) {
    this(changeColors, problemTitle, stereotypes, LinkTargets.ANY);
  }

  private SequenceDiagramRenderer(ChangeColors changeColors, String problemTitle, StereotypeResolver stereotypes,
                                  LinkTargets targets) {
    this.targets = targets;
    this.changeColors = changeColors;
    this.problemTitle = problemTitle;
    this.stereotypes = stereotypes;
  }

  /** @return a renderer which draws the problem icon for a link to a diagram which the targets do not know */
  public SequenceDiagramRenderer withLinkTargets(LinkTargets newTargets) {
    return new SequenceDiagramRenderer(changeColors, problemTitle, stereotypes, newTargets);
  }

  /** @return the scene of the diagram, or a picture of the problem if the source can't be drawn */
  public Scene render(String source) {
    try {
      return layout(new SequenceDiagramParser_V001().parse(source));
    }
    catch (SequenceDiagramParseException | IllegalArgumentException problem) {
      return new ProblemScene(new AwtTextMeasurer()).of(problemTitle, problem.getMessage());
    }
  }

  /** @throws IllegalArgumentException if the model refers to a lifeline which it doesn't have */
  public Scene layout(SequenceDiagramModel_V001 model) {
    return laidOut(model).scene;
  }

  /** @return the colors of the change marks of the host's change sets */
  public ChangePalette changePalette() {
    return new ChangePalette(changeColors);
  }

  /** @return the pale variant of the color of the change set as #rrggbb, for backgrounds */
  public String paleColorOf(String changeSet) {
    return new ChangePalette(changeColors).pale(changeSet);
  }

  /** @return the fill of the head of a lifeline which has no color of its own and no configuration with one */
  public String standardHeadFill() {
    return SequenceDiagramStyle.HEAD_FILL;
  }

  /** @return what the configuration which the stereotype refers to looks like, null if the stereotype is no reference
   * or the host doesn't know the configuration */
  public StereotypeLook stereotypeLookOf(String stereotype) {
    return StereotypeRow.lookOf(stereotype, stereotypes);
  }

  /** @return the sizes which a fragment can't be made smaller than, for the editor */
  public FragmentSizes fragmentSizes() {
    return new SequenceDiagramLayouter(new AwtTextMeasurer(), changeColors, stereotypes).fragmentSizes();
  }

  /** @return the picture of a diagram which has the box alone, for the preview of the style dialog */
  public Scene freeBoxPreview(AbstractShapeModel_V001 box) {
    SequenceDiagramModel_V001 diagram = new SequenceDiagramModel_V001(null);
    diagram.elements.add(box);
    return layout(diagram);
  }

  /** @return the height which the text of the free box needs at its width, the least the editor lets the box be made */
  public double minimumHeightOf(AbstractShapeModel_V001 box) {
    return new ShapeLayouter(new AwtTextMeasurer(), changeColors).minimumHeight(box);
  }

  /** @return the scene of the diagram and where its lifelines and messages are, for the editor
   * @throws IllegalArgumentException if the model refers to a lifeline which it doesn't have */
  public SequenceDiagramLayout laidOut(SequenceDiagramModel_V001 model) {
    return new SequenceDiagramLayouter(new AwtTextMeasurer(), changeColors, stereotypes, targets).laidOut(model);
  }
}
