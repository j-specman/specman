package classman.diagram.classdiagram.render;

import classman.diagram.common.render.FontLayouters;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.LinkBoxLayout;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.LinkLayouter;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.shape.BoxLayer;
import classman.diagram.common.render.shape.BoxLayerLayout;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ScenePolyline;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.classdiagram.model.v001.AbstractBoxModel_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;
import classman.diagram.common.model.v001.PositionModel_V001;
import classman.diagram.common.render.AttachLineLayouter;
import classman.diagram.common.render.AttachLineMarkLayouter;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import static classman.diagram.classdiagram.render.ClassDiagramStyle.STACK_GAP;

/**
 * Turns a class diagram model into a scene. Classes and notes with a position stand there. The others are
 * stacked from top to bottom in source order, centered on one axis, so that relations between neighbors in the
 * stack are straight vertical lines. The relations are drawn above the boxes.
 */
public class ClassDiagramLayouter {
    private final FontLayouters<ClassBoxLayouter> classLayouters;
    private final FontLayouters<NoteBoxLayouter> noteLayouters;
    private final FontLayouters<LinkLayouter> linkLayouters;
    private final FontLayouters<RelationLayouter> relationLayouters;
    private final AttachLineLayouter attachLineLayouter = new AttachLineLayouter();
    private final AttachLineMarkLayouter attachLineMarkLayouter;
    private final CrossingGaps crossingGaps = new CrossingGaps();
    private final BoxLayer freeBoxes;

    /** Lays out diagrams whose change marks all get the color for unknown change sets. */
    public ClassDiagramLayouter(TextMeasurer measurer) {
        this(measurer, ChangeColors.NONE);
    }

    public ClassDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors) {
        this(measurer, changeColors, StereotypeResolver.NONE);
    }

    /** @param stereotypes tells what the stereotypes look like which refer to a configuration of the host */
    public ClassDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver stereotypes) {
        this(measurer, changeColors, stereotypes, LinkTargets.ANY);
    }

    /** @param targets tells which diagrams exist: a link to one which does not shows the problem icon */
    public ClassDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver stereotypes,
                                LinkTargets targets) {
        ChangePalette palette = new ChangePalette(changeColors);
        this.classLayouters = new FontLayouters<>(measurer, (fontMeasurer, font) ->
            new ClassBoxLayouter(fontMeasurer, palette, font, stereotypes));
        this.noteLayouters = new FontLayouters<>(measurer, (fontMeasurer, font) ->
            new NoteBoxLayouter(fontMeasurer, palette, font));
        this.relationLayouters = new FontLayouters<>(measurer, (fontMeasurer, font) ->
            new RelationLayouter(fontMeasurer, palette, font));
        this.linkLayouters = new FontLayouters<>(measurer, (fontMeasurer, font) ->
            new LinkLayouter(fontMeasurer, palette, font, targets));
        this.attachLineMarkLayouter = new AttachLineMarkLayouter(palette);
        this.freeBoxes = new BoxLayer(measurer, changeColors);
    }

    /** @throws IllegalArgumentException if a relation refers to a class ID which isn't in the diagram, or a note to an unknown ID */
    public ClassDiagramScene layout(ClassDiagramModel_V001 model) {
        HiddenElements hidden = new HiddenElements(model);
        Map<LinkModel_V001, LinkBoxLayout> linkLayouts = layoutLinks(model);
        Map<AbstractDiagramElementModel_V001, ClassBoxLayout> boxes = layoutBoxes(model, hidden, linkLayouts);
        Map<AbstractDiagramElementModel_V001, Rectangle2D.Double> areas = placeBoxes(boxes);
        AttachTargetIndex attachTargets = new AttachTargetIndex();

        List<AbstractSceneElement> elements = new ArrayList<>();
        List<AbstractSceneElement> underlays = new ArrayList<>();
        Rectangle2D.Double covered = null;
        for (Map.Entry<AbstractDiagramElementModel_V001, ClassBoxLayout> box : boxes.entrySet()) {
            Rectangle2D.Double area = areas.get(box.getKey());
            elements.addAll(box.getValue().placedAt(area.x, area.y));
            covered = BoxGeometry.union(covered, box.getValue().coveredAt(area.x, area.y));
            if (box.getKey() instanceof ClassModel_V001 classModel) {
                addAttachTargets(attachTargets, classModel, area, box.getValue());
            }
        }
        List<SceneElementArea> elementAreas = new ArrayList<>();
        List<LinkArea> linkAreas = new ArrayList<>();
        List<SceneTextArea> textAreas = new ArrayList<>();
        List<SceneRelationLine> relationLines = new ArrayList<>();
        List<ScenePolyline> drawnLines = new ArrayList<>();
        areas.forEach((element, area) -> {
            if (element instanceof LinkModel_V001 link) {
                linkAreas.add(new LinkArea(link, area, linkLayouts.get(link).hullAt(area.x, area.y)));
                return;
            }
            elementAreas.add(new SceneElementArea(element, area));
            boxes.get(element).textAreasAt(area.x, area.y).forEach((kind, textArea) ->
                textAreas.add(new SceneTextArea(element, kind, textArea)));
            if (element instanceof ClassModel_V001 classModel) {
                textAreas.addAll(boxes.get(element).taggedValueTextAreasAt(classModel, area.x, area.y));
                textAreas.addAll(boxes.get(element).attributeTextAreasAt(classModel, area.x, area.y));
                textAreas.addAll(boxes.get(element).methodTextAreasAt(classModel, area.x, area.y));
            }
        });
        for (AbstractRelationModel_V001 relation : model.relations()) {
            if (hidden.isRelationHidden(relation)) {
                continue;
            }
            RelationLayout relationLayout = relationLayouters.of(relation.style).layout(relation, attachTargets,
                areas.values());
            elements.addAll(relationLayout.elements);
            underlays.addAll(relationLayout.underlay);
            covered = BoxGeometry.union(covered, relationLayout.bounds);
            textAreas.addAll(relationLayout.textAreas);
            relationLines.add(new SceneRelationLine(relation, relationLayout.line, relationLayout.decorations));
            drawnLines.add(relationLayout.line);
            attachTargets.add(relation.id, new RelationAttachTarget(relationLayout.path));
        }
        Map<ScenePolyline, List<ScenePolyline>> crossedLines = crossingGaps.piecesOfCrossed(drawnLines);
        elements = crossingGaps.withGaps(elements, crossedLines);
        relationLines.replaceAll(relationLine ->
            relationLine.withDrawnLines(crossedLines.getOrDefault(relationLine.line, List.of(relationLine.line))));
        List<SceneAttachLine> attachLines = attachLines(model, areas, linkLayouts, attachTargets, hidden);
        for (SceneAttachLine attachLine : attachLines) {
            underlays.addAll(attachLineMarkLayouter.underlay(attachLine.attachLine, attachLine.line));
            elements.add(attachLine.line);
            elements.addAll(attachLineMarkLayouter.overlay(attachLine.attachLine, attachLine.line));
            covered = BoxGeometry.union(covered, attachLine.line.bounds());
        }
        elements.addAll(0, underlays);
        BoxLayerLayout boxLayer = freeBoxes.layout(model.freeBoxes());
        elements.addAll(0, boxLayer.elements);
        covered = BoxGeometry.union(covered, boxLayer.covered);
        if (covered == null) {
            return new ClassDiagramScene(elements, elementAreas, textAreas, relationLines, attachLines, attachTargets,
                boxLayer.boxes, linkAreas, 0, 0, 0, 0);
        }
        return new ClassDiagramScene(elements, elementAreas, textAreas, relationLines, attachLines, attachTargets,
            boxLayer.boxes, linkAreas, covered.x, covered.y, covered.width, covered.height);
    }

    private void addAttachTargets(AttachTargetIndex attachTargets, ClassModel_V001 classModel,
                                  Rectangle2D.Double classArea, ClassBoxLayout box) {
        attachTargets.add(classModel.id, new ClassAttachTarget(classArea));
        box.memberAreasAt(classArea.x, classArea.y).forEach((id, memberArea) ->
            attachTargets.add(id, new MemberAttachTarget(memberArea)));
    }

    private Map<AbstractDiagramElementModel_V001, ClassBoxLayout> layoutBoxes(ClassDiagramModel_V001 model,
                                                                         HiddenElements hidden,
                                                                         Map<LinkModel_V001, LinkBoxLayout> linkLayouts) {
        Map<AbstractDiagramElementModel_V001, ClassBoxLayout> boxes = new LinkedHashMap<>();
        for (AbstractDiagramElementModel_V001 element : model.elements) {
            if (element instanceof ClassModel_V001 classModel) {
                boxes.put(classModel, classLayouters.of(classModel.style).layout(classModel));
            } else if (element instanceof NoteModel_V001 note && !hidden.isNoteHidden(note)) {
                boxes.put(note, noteLayouters.of(note.style).layout(note));
            } else if (element instanceof LinkModel_V001 link) {
                boxes.put(link, boxOf(linkLayouts.get(link)));
            }
        }
        return boxes;
    }

    private Map<LinkModel_V001, LinkBoxLayout> layoutLinks(ClassDiagramModel_V001 model) {
        Map<LinkModel_V001, LinkBoxLayout> layouts = new IdentityHashMap<>();
        for (LinkModel_V001 link : model.links()) {
            layouts.put(link, linkLayouters.of(TextFont.DEFAULT).layout(link));
        }
        return layouts;
    }

    /** A link has no compartments and no text which the user can change in place. */
    private ClassBoxLayout boxOf(LinkBoxLayout link) {
        return new ClassBoxLayout(link.width, link.height, link.placedAt(0, 0), Map.of(), link.outset, Map.of());
    }

    /** Boxes with a position stand there, the others are stacked. */
    private Map<AbstractDiagramElementModel_V001, Rectangle2D.Double> placeBoxes(
            Map<AbstractDiagramElementModel_V001, ClassBoxLayout> boxes) {
        double axis = stackWidth(boxes) / 2;
        double stackY = 0;
        Map<AbstractDiagramElementModel_V001, Rectangle2D.Double> areas = new LinkedHashMap<>();
        for (Map.Entry<AbstractDiagramElementModel_V001, ClassBoxLayout> box : boxes.entrySet()) {
            ClassBoxLayout layout = box.getValue();
            PositionModel_V001 position = positionOf(box.getKey());
            if (position == null) {
                areas.put(box.getKey(), new Rectangle2D.Double(axis - layout.width / 2, stackY, layout.width, layout.height));
                stackY += layout.height + STACK_GAP;
            } else {
                areas.put(box.getKey(), new Rectangle2D.Double(position.x, position.y, layout.width, layout.height));
            }
        }
        return areas;
    }

    private PositionModel_V001 positionOf(AbstractDiagramElementModel_V001 element) {
        if (element instanceof LinkModel_V001 link) {
            return new PositionModel_V001(link.x, link.y);
        }
        return ((AbstractBoxModel_V001) element).position;
    }

    private double stackWidth(Map<AbstractDiagramElementModel_V001, ClassBoxLayout> boxes) {
        double widest = 0;
        for (Map.Entry<AbstractDiagramElementModel_V001, ClassBoxLayout> box : boxes.entrySet()) {
            if (positionOf(box.getKey()) == null) {
                widest = Math.max(widest, box.getValue().width);
            }
        }
        return widest;
    }

    /** The dashed lines from the notes, classes and links to the elements they are attached to, except those which lead
     * to attributes in a hidden compartment.
     * @throws IllegalArgumentException if a dashed line starts at a note, class or link which the diagram doesn't have,
     * or leads to an element which it doesn't have */
    private List<SceneAttachLine> attachLines(ClassDiagramModel_V001 model,
            Map<AbstractDiagramElementModel_V001, Rectangle2D.Double> areas,
            Map<LinkModel_V001, LinkBoxLayout> linkLayouts, AttachTargetIndex attachTargets,
            HiddenElements hidden) {
        List<SceneAttachLine> lines = new ArrayList<>();
        for (AttachLineModel_V001 attachLine : model.attachLines()) {
            if (hidden.isTargetHidden(attachLine.targetId)) {
                continue;
            }
            AbstractDiagramElementModel_V001 start = startOf(model, attachLine);
            Rectangle2D.Double startArea = areas.get(start);
            lines.add(new SceneAttachLine(attachLine, start, attachLineLayouter.layout(startArea,
                hullOf(start, startArea, linkLayouts), attachTargets.find(attachLine.targetId), waypoints(attachLine),
                attachLine.start, attachLine.end, attachLineMarkLayouter.lineColor(attachLine))));
        }
        return lines;
    }

    /** The shape of a link which a line leaves: its icon and its name. A class or a note is what it shows. */
    private List<Rectangle2D.Double> hullOf(AbstractDiagramElementModel_V001 start, Rectangle2D.Double area,
                                            Map<LinkModel_V001, LinkBoxLayout> linkLayouts) {
        return start instanceof LinkModel_V001 link ? linkLayouts.get(link).hullAt(area.x, area.y) : List.of();
    }

    private AbstractDiagramElementModel_V001 startOf(ClassDiagramModel_V001 model, AttachLineModel_V001 attachLine) {
        AbstractBoxModel_V001 box = model.boxWithId(attachLine.startId);
        if (box != null) {
            return box;
        }
        LinkModel_V001 link = model.linkWithId(attachLine.startId);
        if (link == null) {
            throw new IllegalArgumentException("The diagram has no box or link with the ID " + attachLine.startId
                + ", a dashed line starts at it");
        }
        return link;
    }

    private List<Point2D.Double> waypoints(AttachLineModel_V001 attachLine) {
        List<Point2D.Double> waypoints = new ArrayList<>();
        for (PositionModel_V001 waypoint : attachLine.waypoints) {
            waypoints.add(new Point2D.Double(waypoint.x, waypoint.y));
        }
        return waypoints;
    }
}
