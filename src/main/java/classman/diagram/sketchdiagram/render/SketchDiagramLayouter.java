package classman.diagram.sketchdiagram.render;

import classman.diagram.common.render.shape.ShapePaths;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.common.render.shape.ShapeLayouter;
import classman.model.v001.shared.AbstractElementModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.LinkBoxLayout;
import classman.diagram.common.render.LinkLayouter;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.model.v001.shape.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import classman.diagram.sketchdiagram.model.v001.LineModel_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.rules.SketchRuleChecker_V001;
import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import static classman.diagram.common.render.DiagramStyle.ARROW_HALF_WIDTH;

/**
 * Turns a sketch diagram model into a scene. The elements are drawn in the order of the source, the last one on top.
 * Shapes stand where their place says; a line runs from its start over its waypoints to its end, glued ends stand at the
 * border of their shapes. Groups only tell which elements belong together, they draw nothing.
 */
public class SketchDiagramLayouter {
    private final ShapeLayouter shapeLayouter;
    private final SketchLineLayouter lineLayouter;
    private final LinkLayouter linkLayouter;
    private final SketchRuleChecker_V001 ruleChecker = new SketchRuleChecker_V001();

    public SketchDiagramLayouter(TextMeasurer measurer) {
        this(measurer, ChangeColors.NONE);
    }

    public SketchDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors) {
        this(measurer, changeColors, StereotypeResolver.NONE);
    }

    /** @param icons gives the pictures which icons refer to by the name of a configuration of the host */
    public SketchDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver icons) {
        this(measurer, changeColors, icons, LinkTargets.ANY);
    }

    /** @param targets tells which diagrams exist: a link to one which does not shows the problem icon */
    public SketchDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver icons,
                                 LinkTargets targets) {
        this.shapeLayouter = new ShapeLayouter(measurer, changeColors, icons);
        this.lineLayouter = new SketchLineLayouter(changeColors);
        this.linkLayouter = new LinkLayouter(measurer.forFont(TextFont.DEFAULT), new ChangePalette(changeColors),
            TextFont.DEFAULT, targets);
    }

    /** @return the scene of the diagram */
    public Scene layout(SketchDiagramModel_V001 model) {
        return laidOut(model).scene;
    }

    /** @return the scene of the diagram and where its shapes and lines are
     * @throws IllegalArgumentException if two elements have the same ID, or an end of a line is glued to an ID which
     * no shape has */
    public SketchDiagramLayout laidOut(SketchDiagramModel_V001 model) {
        checkIntegrity(model);
        Map<AbstractElementModel_V001, ShapeLayout> shapes = new IdentityHashMap<>();
        Map<AbstractElementModel_V001, LineLayout> lines = new IdentityHashMap<>();
        Map<LinkModel_V001, LinkBoxLayout> links = new IdentityHashMap<>();
        Map<String, PerimeterAttachTarget> targets = layOutShapes(model, shapes, lines, links);

        SceneStack stack = new SceneStack();
        List<ShapeLayout> shapeLayouts = new ArrayList<>();
        List<LineLayout> lineLayouts = new ArrayList<>();
        List<LinkArea> linkAreas = new ArrayList<>();
        Rectangle2D.Double covered = null;
        for (AbstractElementModel_V001 element : model.allElements()) {
            if (shapes.containsKey(element)) {
                ShapeLayout shape = shapes.get(element);
                shapeLayouts.add(shape);
                stack.putShape(shape.below, shape.elements);
                covered = BoxGeometry.union(covered, shape.frame);
            }
            else if (element instanceof LinkModel_V001 link) {
                LinkBoxLayout layout = links.get(link);
                linkAreas.add(new LinkArea(link, frameOf(link, layout), layout.hullAt(link.x, link.y)));
                stack.putShape(layout.markAt(link.x, link.y), layout.drawnAt(link.x, link.y));
                covered = BoxGeometry.union(covered, layout.coveredAt(link.x, link.y));
            }
            else if (element instanceof LineModel_V001 line) {
                LineLayout laidOut = lines.computeIfAbsent(line, key -> lineLayouter.layout(line, targets));
                lineLayouts.add(laidOut);
                if (line.isClosed()) {
                    stack.putShape(laidOut.below, laidOut.elements);
                }
                else {
                    stack.putLine(laidOut.below, laidOut.elements);
                }
                covered = BoxGeometry.union(covered, boundsOf(laidOut));
            }
        }
        List<AbstractSceneElement> elements = stack.elements();
        Scene scene = covered == null ? new Scene(elements, linkAreas, 0, 0, 0, 0)
            : new Scene(elements, linkAreas, covered.x, covered.y, covered.width, covered.height);
        return new SketchDiagramLayout(scene, shapeLayouts, lineLayouts, linkAreas);
    }

    private void checkIntegrity(SketchDiagramModel_V001 model) {
        List<String> problems = ruleChecker.problems(model);
        if (!problems.isEmpty()) {
            throw new IllegalArgumentException(problems.get(0));
        }
    }

    /** Lays out what the glued ends of lines depend on: the shapes and links, and the closed lines, whose ends are free. */
    private Map<String, PerimeterAttachTarget> layOutShapes(SketchDiagramModel_V001 model,
            Map<AbstractElementModel_V001, ShapeLayout> shapes, Map<AbstractElementModel_V001, LineLayout> lines,
            Map<LinkModel_V001, LinkBoxLayout> links) {
        Map<String, PerimeterAttachTarget> targets = new HashMap<>();
        for (AbstractElementModel_V001 element : model.allElements()) {
            List<Point2D.Double> border = null;
            if (element instanceof AbstractShapeModel_V001 shape) {
                ShapeLayout layout = shapeLayouter.layout(shape);
                shapes.put(shape, layout);
                border = ShapePaths.of(layout);
            }
            else if (element instanceof LinkModel_V001 link) {
                LinkBoxLayout layout = linkLayouter.layout(link);
                links.put(link, layout);
                border = layout.outlineAt(link.x, link.y);
            }
            else if (element instanceof LineModel_V001 line && line.isClosed()) {
                LineLayout layout = lineLayouter.layout(line, Map.of());
                lines.put(line, layout);
                border = layout.path;
            }
            if (border != null && element.id != null) {
                targets.put(element.id, new PerimeterAttachTarget(border));
            }
        }
        return targets;
    }

    private Rectangle2D.Double frameOf(LinkModel_V001 link, LinkBoxLayout layout) {
        return new Rectangle2D.Double(link.x, link.y, layout.width, layout.height);
    }

    /** The smallest rectangle around the path of the line, and around its arrowheads. */
    private Rectangle2D.Double boundsOf(LineLayout layout) {
        Rectangle2D.Double bounds = new Rectangle2D.Double(layout.path.get(0).x, layout.path.get(0).y, 0, 0);
        for (Point2D.Double point : layout.path) {
            bounds.add(point);
        }
        double reach = arrowheadReach(layout.line);
        bounds.setRect(bounds.x - reach, bounds.y - reach, bounds.width + 2 * reach, bounds.height + 2 * reach);
        return bounds;
    }

    /** @return how far the arrowheads of the line reach to the side of its path, 0 for a line without arrowheads */
    private double arrowheadReach(LineModel_V001 line) {
        double scale = 0;
        if (line.startArrowhead != Arrowhead_V001.NONE) {
            scale = line.startArrowSize.scale;
        }
        if (line.endArrowhead != Arrowhead_V001.NONE) {
            scale = Math.max(scale, line.endArrowSize.scale);
        }
        return ARROW_HALF_WIDTH * scale;
    }
}
