package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.shape.IconProblem;
import classman.diagram.common.render.shape.ShapeLayouter;
import classman.diagram.common.render.AwtTextMeasurer;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.ProblemScene;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParseException;
import classman.diagram.sketchdiagram.model.v001.io.SketchDiagramParser_V001;

/** The way a host application gets the picture of a sketch diagram from its source text. What only the host knows, the
 * colors of its change sets and the words of its language, is given to the constructor. */
public final class SketchDiagramRenderer {
    private final ChangeColors changeColors;
    private final String problemTitle;
    private final StereotypeResolver icons;
    private final LinkTargets targets;

    /** @param problemTitle headline of the picture shown instead of a diagram which can't be drawn */
    public SketchDiagramRenderer(ChangeColors changeColors, String problemTitle) {
        this(changeColors, problemTitle, StereotypeResolver.NONE);
    }

    /** @param icons gives the pictures which icons of the diagram refer to by the name of a configuration of the host */
    public SketchDiagramRenderer(ChangeColors changeColors, String problemTitle, StereotypeResolver icons) {
        this(changeColors, problemTitle, icons, LinkTargets.ANY);
    }

    private SketchDiagramRenderer(ChangeColors changeColors, String problemTitle, StereotypeResolver icons,
                                  LinkTargets targets) {
        this.targets = targets;
        this.icons = icons;
        this.changeColors = changeColors;
        this.problemTitle = problemTitle;
    }

    /** @return a renderer which draws the problem icon for a link to a diagram which the targets do not know */
    public SketchDiagramRenderer withLinkTargets(LinkTargets newTargets) {
        return new SketchDiagramRenderer(changeColors, problemTitle, icons, newTargets);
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

    /** @return why the icon of the configuration of that name shows the problem icon, NONE if it shows its picture */
    public IconProblem problemOf(String iconName) {
        return IconProblem.of(icons.lookOf(iconName));
    }

    /** @return the colors of the change marks of the host's change sets */
    public ChangePalette changePalette() {
        return new ChangePalette(changeColors);
    }

    /** @throws IllegalArgumentException if two elements have the same ID, or a line is glued to an ID which no shape has */
    public Scene layout(SketchDiagramModel_V001 model) {
        return laidOut(model).scene;
    }

    /** @return the picture of a diagram which has the shape alone, for the preview of the style dialog */
    public Scene previewOf(AbstractShapeModel_V001 shape) {
        SketchDiagramModel_V001 diagram = new SketchDiagramModel_V001(null);
        diagram.elements.add(shape);
        return laidOut(diagram).scene;
    }

    /** @return the height which the text of the shape needs at its width, the least the editor lets the shape be made */
    public double minimumHeightOf(AbstractShapeModel_V001 shape) {
        return new ShapeLayouter(new AwtTextMeasurer(), changeColors, icons).minimumHeight(shape);
    }

    /** @return the width at which the text of the shape fits without more wrapping than it has in its own line breaks, the
     * width of the shape if the text is wider than that */
    public double fittingWidthOf(AbstractShapeModel_V001 shape) {
        return new ShapeLayouter(new AwtTextMeasurer(), changeColors, icons).fittingWidth(shape);
    }

    /** @return the scene of the diagram and where its shapes and lines are, for the editor
     * @throws IllegalArgumentException if two elements have the same ID, or a line is glued to an ID which no shape has */
    public SketchDiagramLayout laidOut(SketchDiagramModel_V001 model) {
        return new SketchDiagramLayouter(new AwtTextMeasurer(), changeColors, icons, targets).laidOut(model);
    }
}
