package classman.sketchdiagram.render;

import classman.common.render.AwtTextMeasurer;
import classman.common.render.ChangeColors;
import classman.common.render.ChangePalette;
import classman.common.render.ProblemScene;
import classman.common.render.Scene;
import classman.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.sketchdiagram.model.v001.io.SketchDiagramParser_V001;

/** The way a host application gets the picture of a sketch diagram from its source text. What only the host knows, the
 * colors of its change sets and the words of its language, is given to the constructor. */
public final class SketchDiagramRenderer {
    private final ChangeColors changeColors;
    private final String problemTitle;

    /** @param problemTitle headline of the picture shown instead of a diagram which can't be drawn */
    public SketchDiagramRenderer(ChangeColors changeColors, String problemTitle) {
        this.changeColors = changeColors;
        this.problemTitle = problemTitle;
    }

    /** @return the scene of the diagram, or a picture of the problem if the source can't be drawn */
    public Scene render(String source) {
        try {
            return layout(new SketchDiagramParser_V001().parse(source));
        }
        catch (SketchDiagramParseException | IllegalArgumentException problem) {
            return new ProblemScene(new AwtTextMeasurer()).of(problemTitle, problem.getMessage());
        }
    }

    /** @return the colors of the change marks of the host's change sets */
    public ChangePalette changePalette() {
        return new ChangePalette(changeColors);
    }

    /** @throws IllegalArgumentException if two elements have the same ID, or a line is glued to an ID which no shape has */
    public Scene layout(SketchDiagramModel_V001 model) {
        return laidOut(model).scene;
    }

    /** @return the height which the text of the shape needs at its width, the least the editor lets the shape be made */
    public double minimumHeightOf(AbstractShapeModel_V001 shape) {
        return new SketchShapeLayouter(new AwtTextMeasurer(), changeColors).minimumHeight(shape);
    }

    /** @return the width at which the text of the shape fits without more wrapping than it has in its own line breaks, the
     * width of the shape if the text is wider than that */
    public double fittingWidthOf(AbstractShapeModel_V001 shape) {
        return new SketchShapeLayouter(new AwtTextMeasurer(), changeColors).fittingWidth(shape);
    }

    /** @return the scene of the diagram and where its shapes and lines are, for the editor
     * @throws IllegalArgumentException if two elements have the same ID, or a line is glued to an ID which no shape has */
    public SketchDiagramLayout laidOut(SketchDiagramModel_V001 model) {
        return new SketchDiagramLayouter(new AwtTextMeasurer(), changeColors).laidOut(model);
    }
}
