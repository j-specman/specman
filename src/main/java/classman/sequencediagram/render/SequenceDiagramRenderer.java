package classman.sequencediagram.render;

import classman.classdiagram.render.AwtTextMeasurer;
import classman.classdiagram.render.ChangeColors;
import classman.classdiagram.render.ChangePalette;
import classman.classdiagram.render.ProblemScene;
import classman.classdiagram.render.Scene;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.sequencediagram.model.v001.io.SequenceDiagramParseException;
import classman.sequencediagram.model.v001.io.SequenceDiagramParser_V001;

/** The way a host application gets the picture of a sequence diagram from its source text. What only the host knows,
 * the colors of its change sets and the words of its language, is given to the constructor. */
public final class SequenceDiagramRenderer {
  private final ChangeColors changeColors;
  private final String problemTitle;

  /** @param problemTitle headline of the picture shown instead of a diagram which can't be drawn */
  public SequenceDiagramRenderer(ChangeColors changeColors, String problemTitle) {
    this.changeColors = changeColors;
    this.problemTitle = problemTitle;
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

  /** @return the pale variant of the color of the change set as #rrggbb, for backgrounds */
  public String paleColorOf(String changeSet) {
    return new ChangePalette(changeColors).pale(changeSet);
  }

  /** @return the scene of the diagram and where its lifelines and messages are, for the editor
   * @throws IllegalArgumentException if the model refers to a lifeline which it doesn't have */
  public SequenceDiagramLayout laidOut(SequenceDiagramModel_V001 model) {
    return new SequenceDiagramLayouter(new AwtTextMeasurer(), changeColors).laidOut(model);
  }
}
