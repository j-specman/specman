package classman.diagram.classdiagram.render;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneConnectionLine;
import classman.diagram.common.render.shape.ShapeLayout;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;

/** Everything which is drawn for a class diagram, and where its boxes, texts and lines are, for whoever has to find
 * them with the mouse. */
public class ClassDiagramScene extends Scene {
    /** Where the boxes of the diagram are, in the order they are drawn. */
    public final List<SceneElementArea> elementAreas;
    /** Where the texts are which the user can change in place, in the order they are drawn. */
    public final List<SceneTextArea> textAreas;
    /** Where the texts would stand which a relation doesn't have yet, so that the user can create them. They are no
     * part of the picture. */
    public final List<SceneTextArea> placeholderAreas;
    /** The lines of the relations, in the order they are drawn. */
    public final List<SceneRelationLine> relationLines;
    /** The dashed lines from the notes to what they are attached to, in the order they are drawn. */
    public final List<SceneAttachLine> attachLines;
    /** The things notes can be attached to: classes, attributes which have an ID, relations. */
    public final AttachTargetIndex attachTargets;
    /** The free boxes below everything else, in the order they are drawn. */
    public final List<ShapeLayout> freeBoxes;
    /** Where the links are, in the order they are drawn: for whoever finds them with the mouse, and for the list of
     * what the picture leads to. */
    public final List<LinkArea> linkAreas;

    public ClassDiagramScene(List<AbstractSceneElement> elements, double x, double y, double width, double height) {
        this(elements, List.of(), List.of(), List.of(), List.of(), x, y, width, height);
    }

    /** @param textAreas the areas of the texts, including the placeholders, which the scene keeps apart */
    public ClassDiagramScene(List<AbstractSceneElement> elements, List<SceneElementArea> elementAreas,
                             List<SceneTextArea> textAreas, List<SceneRelationLine> relationLines,
                             List<SceneAttachLine> attachLines, double x, double y, double width, double height) {
        this(elements, elementAreas, textAreas, relationLines, attachLines, new AttachTargetIndex(), x, y, width, height);
    }

    /** @param attachTargets the things notes can be attached to, found by their IDs */
    public ClassDiagramScene(List<AbstractSceneElement> elements, List<SceneElementArea> elementAreas,
                             List<SceneTextArea> textAreas, List<SceneRelationLine> relationLines,
                             List<SceneAttachLine> attachLines, AttachTargetIndex attachTargets, double x, double y,
                             double width, double height) {
        this(elements, elementAreas, textAreas, relationLines, attachLines, attachTargets, List.of(), x, y, width, height);
    }

    /** @param freeBoxes the boxes which lie below all parts of the diagram */
    public ClassDiagramScene(List<AbstractSceneElement> elements, List<SceneElementArea> elementAreas,
                             List<SceneTextArea> textAreas, List<SceneRelationLine> relationLines,
                             List<SceneAttachLine> attachLines, AttachTargetIndex attachTargets,
                             List<ShapeLayout> freeBoxes, double x, double y, double width, double height) {
        this(elements, elementAreas, textAreas, relationLines, attachLines, attachTargets, freeBoxes, List.of(), x, y,
            width, height);
    }

    /** @param linkAreas where the links are, in the order they are drawn */
    public ClassDiagramScene(List<AbstractSceneElement> elements, List<SceneElementArea> elementAreas,
                             List<SceneTextArea> textAreas, List<SceneRelationLine> relationLines,
                             List<SceneAttachLine> attachLines, AttachTargetIndex attachTargets,
                             List<ShapeLayout> freeBoxes, List<LinkArea> linkAreas, double x, double y, double width,
                             double height) {
        super(elements, x, y, width, height);
        this.freeBoxes = List.copyOf(freeBoxes);
        this.linkAreas = List.copyOf(linkAreas);
        this.elementAreas = List.copyOf(elementAreas);
        this.textAreas = textAreas.stream().filter(area -> !area.placeholder).toList();
        this.placeholderAreas = textAreas.stream().filter(area -> area.placeholder).toList();
        this.relationLines = List.copyOf(relationLines);
        this.attachLines = List.copyOf(attachLines);
        this.attachTargets = attachTargets;
    }

    /** @return the box at the point, the one drawn on top if boxes overlap, null if there is none */
    public SceneElementArea elementAreaAt(Point2D point) {
        for (int i = elementAreas.size() - 1; i >= 0; i--) {
            if (elementAreas.get(i).area.contains(point)) {
                return elementAreas.get(i);
            }
        }
        return null;
    }

    /** @return where the element is drawn, null if it is not a box of this scene */
    public SceneElementArea elementAreaOf(AbstractDiagramElementModel_V001 element) {
        for (SceneElementArea elementArea : elementAreas) {
            if (elementArea.element == element) {
                return elementArea;
            }
        }
        return null;
    }

    /** @return the link at the point, the one drawn on top if links overlap, null if there is none */
    public LinkArea linkAreaAt(Point2D point) {
        for (int i = linkAreas.size() - 1; i >= 0; i--) {
            if (linkAreas.get(i).frame.contains(point)) {
                return linkAreas.get(i);
            }
        }
        return null;
    }

    /** @return where the link is drawn, null if it is not a link of this scene */
    public LinkArea linkAreaOf(AbstractDiagramElementModel_V001 link) {
        for (LinkArea candidate : linkAreas) {
            if (candidate.link == link) {
                return candidate;
            }
        }
        return null;
    }

    /** @return the area which the class, note or link takes, null if it is none of them or not in the scene */
    public Rectangle2D frameOf(AbstractDiagramElementModel_V001 element) {
        LinkArea link = linkAreaOf(element);
        if (link != null) {
            return link.frame;
        }
        SceneElementArea area = elementAreaOf(element);
        return area != null ? area.area : null;
    }

    /** @return where the free box is drawn, null if it is not a free box of this scene */
    public ShapeLayout freeBoxOf(AbstractDiagramElementModel_V001 box) {
        for (ShapeLayout candidate : freeBoxes) {
            if (candidate.shape == box) {
                return candidate;
            }
        }
        return null;
    }

    /** @return the line of a relation or an anchor which is at most the tolerance away from the point, the closest one
     * if there are several, an anchor if it is as close as a relation, null if there is none */
    public SceneConnectionLine connectionLineAt(Point2D point, double tolerance) {
        SceneConnectionLine closest = null;
        double closestDistance = tolerance;
        for (SceneConnectionLine candidate : connectionLines()) {
            double distance = candidate.distanceTo(point);
            if (distance <= closestDistance) {
                closest = candidate;
                closestDistance = distance;
            }
        }
        return closest;
    }

    private List<SceneConnectionLine> connectionLines() {
        List<SceneConnectionLine> lines = new ArrayList<>(relationLines);
        lines.addAll(attachLines);
        return lines;
    }

    /** @return where the relation's line is drawn, null if it is not a relation of this scene */
    public SceneRelationLine relationLineOf(AbstractDiagramElementModel_V001 relation) {
        for (SceneRelationLine relationLine : relationLines) {
            if (relationLine.relation == relation) {
                return relationLine;
            }
        }
        return null;
    }

    /** @return where the dashed line is drawn, null if it is not an attach line of this scene */
    public SceneAttachLine attachLineOf(AbstractDiagramElementModel_V001 attachLine) {
        for (SceneAttachLine candidate : attachLines) {
            if (candidate.attachLine == attachLine) {
                return candidate;
            }
        }
        return null;
    }

    /** @return the same scene with the line and the marks at its ends drawn with another stroke width, each in its
     * place in the order of drawing, so that the marks stay above the line */
    public ClassDiagramScene withStrokeWidth(SceneConnectionLine connectionLine, double strokeWidth) {
        SceneConnectionLine wider = connectionLine.withStrokeWidth(strokeWidth);
        Map<AbstractSceneElement, AbstractSceneElement> replacements = new IdentityHashMap<>();
        for (int i = 0; i < wider.drawnLines().size(); i++) {
            replacements.put(connectionLine.drawnLines().get(i), wider.drawnLines().get(i));
        }
        for (int i = 0; i < wider.decorations.size(); i++) {
            replacements.put(connectionLine.decorations.get(i), wider.decorations.get(i));
        }
        List<AbstractSceneElement> widerElements = elementsReplacing(replacements);
        List<SceneRelationLine> widerRelationLines = new ArrayList<>();
        for (SceneRelationLine candidate : relationLines) {
            widerRelationLines.add(candidate == connectionLine ? (SceneRelationLine) wider : candidate);
        }
        List<SceneAttachLine> widerAnchorLines = new ArrayList<>();
        for (SceneAttachLine candidate : attachLines) {
            widerAnchorLines.add(candidate == connectionLine ? (SceneAttachLine) wider : candidate);
        }
        List<SceneTextArea> allTextAreas = new ArrayList<>(textAreas);
        allTextAreas.addAll(placeholderAreas);
        return new ClassDiagramScene(widerElements, elementAreas, allTextAreas, widerRelationLines, widerAnchorLines,
            attachTargets, freeBoxes, linkAreas, x, y, width, height);
    }

    /** @return the placeholder at the point, null if there is none */
    public SceneTextArea placeholderAt(Point2D point) {
        for (int i = placeholderAreas.size() - 1; i >= 0; i--) {
            if (placeholderAreas.get(i).hitArea().contains(point)) {
                return placeholderAreas.get(i);
            }
        }
        return null;
    }

    /** @return the text at the point, the one drawn on top if they overlap, null if there is none */
    public SceneTextArea textAreaAt(Point2D point) {
        for (int i = textAreas.size() - 1; i >= 0; i--) {
            if (textAreas.get(i).hitArea().contains(point)) {
                return textAreas.get(i);
            }
        }
        return null;
    }
}
