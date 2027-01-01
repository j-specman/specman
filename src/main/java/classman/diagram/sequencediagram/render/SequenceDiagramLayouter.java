package classman.diagram.sequencediagram.render;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.BoxGeometry;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.FontLayouters;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneLine;
import classman.diagram.common.render.LinkTargets;
import classman.diagram.common.render.StereotypeResolver;
import classman.diagram.common.render.StereotypeRow;
import classman.diagram.common.render.TextFont;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.shape.BoxLayer;
import classman.diagram.common.render.shape.BoxLayerLayout;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.rules.RuleViolation_V001;
import classman.diagram.sequencediagram.model.v001.rules.SequenceRuleChecker_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.END_CROSS_HALF;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.FIRST_MESSAGE_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.FRAGMENT_TOP_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.LIFELINE_TAIL;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.MESSAGE_GAP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.OPEN_END_DISTANCE;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ROW_CLEARANCE;

/**
 * Turns a sequence diagram model into a scene. The lifelines stand side by side with their heads at the top and a
 * dashed line below. The messages follow in source order from top to bottom, each as an arrow between two lifelines
 * with its text above it. The notes stand where their position says or in a column right of everything else.
 */
public class SequenceDiagramLayouter {
    private final FontLayouters<LifelineHeadLayouter> headLayouters;
    private final LifelineLineLayouter lineLayouter;
    private final DestroyLayouter destroyLayouter;
    private final MessageLayouter messageLayouter;
    private final ActivationLayouter activationLayouter;
    private final FontLayouters<FragmentLayouter> fragmentLayouters;
    private final NotePlacer notePlacer;
    private final LinkPlacer linkPlacer;
    private final AnchorLineLayouter anchorLineLayouter;
    private final BoxLayer freeBoxes;
    private final StereotypeResolver stereotypes;
    private final LifelinePlacer placer = new LifelinePlacer();
    private final SequenceRuleChecker_V001 ruleChecker = new SequenceRuleChecker_V001();

    /** Lays out diagrams whose change marks all get the color for unknown change sets. */
    public SequenceDiagramLayouter(TextMeasurer measurer) {
        this(measurer, ChangeColors.NONE);
    }

    public SequenceDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors) {
        this(measurer, changeColors, StereotypeResolver.NONE);
    }

    /** @param stereotypes tells what a stereotype looks like which refers to a configuration of the host */
    public SequenceDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver stereotypes) {
        this(measurer, changeColors, stereotypes, LinkTargets.ANY);
    }

    /** @param targets tells which diagrams exist: a link to one which does not shows the problem icon */
    public SequenceDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver stereotypes,
                                   LinkTargets targets) {
        this.stereotypes = stereotypes;
        TextMeasurer fontMeasurer = measurer.forFont(TextFont.DEFAULT);
        ChangePalette palette = new ChangePalette(changeColors);
        this.headLayouters = new FontLayouters<>(measurer,
            (headMeasurer, font) -> new LifelineHeadLayouter(headMeasurer, font, palette, stereotypes));
        this.lineLayouter = new LifelineLineLayouter(palette);
        this.destroyLayouter = new DestroyLayouter(palette);
        this.messageLayouter = new MessageLayouter(fontMeasurer, TextFont.DEFAULT, palette);
        this.activationLayouter = new ActivationLayouter(palette);
        this.fragmentLayouters = new FontLayouters<>(measurer,
            (fragmentMeasurer, font) -> new FragmentLayouter(fragmentMeasurer, font, palette, stereotypes));
        this.notePlacer = new NotePlacer(measurer, palette);
        this.linkPlacer = new LinkPlacer(measurer, palette, targets);
        this.anchorLineLayouter = new AnchorLineLayouter(palette);
        this.freeBoxes = new BoxLayer(measurer, changeColors);
    }

    /** @return the least sizes of a fragment with these fonts */
    public FragmentSizes fragmentSizes() {
        return new FragmentSizes(fragmentLayouters.of(new ElementStyleModel_V001()));
    }

    /** @return the scene of the diagram */
    public Scene layout(SequenceDiagramModel_V001 model) {
        return laidOut(model).scene;
    }

    /** @return the scene of the diagram and where its lifelines are
     * @throws IllegalArgumentException if a message refers to an ID which no lifeline has, or a return, create or delete
     * starts and ends at the same lifeline, or a create isn't the first message which touches its lifeline, or a
     * message touches a lifeline after a delete destroyed it, or an activation refers to an ID which no lifeline or
     * message has, or ends before it starts, or a message names an activation which the diagram doesn't have or which
     * stands on another lifeline than that end of the message, or at an end which has no activation, or an
     * anchor line starts at an ID which no note has or leads to an ID which no lifeline or message has */
    public SequenceDiagramLayout laidOut(SequenceDiagramModel_V001 model) {
        checkIntegrity(model);
        SequenceDiagramLayout withoutBars = laidOut(model, List.of());
        if (withoutBars.activationAreas.isEmpty()) {
            return withoutBars;
        }
        return laidOut(model, withoutBars.activationAreas);
    }

    private void checkIntegrity(SequenceDiagramModel_V001 model) {
        List<RuleViolation_V001> violations = ruleChecker.checkIntegrity(model);
        if (!violations.isEmpty()) {
            throw new IllegalArgumentException(violations.get(0).message);
        }
    }

    /** @param bars the bars of the activations, where the arrows which touch them end. The rows don't depend on where
     * the arrows end, so the bars of a layout without bars are the bars of the one with them. */
    private SequenceDiagramLayout laidOut(SequenceDiagramModel_V001 model, List<ActivationArea> bars) {
        Map<LifelineModel_V001, LifelineHeadLayout> heads = new LinkedHashMap<>();
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            heads.put(lifeline, headLayouters.of(lifeline.style).layout(lifeline));
        }
        Map<LifelineModel_V001, Double> lefts = placer.leftsOf(heads);
        Map<String, Double> centers = centersById(heads, lefts);
        Map<LifelineModel_V001, LifelineHeadLayout> topHeads = withoutConstructed(heads, model);
        double headsBottom = topHeads.values().stream().mapToDouble(head -> head.height).max().orElse(0);

        List<AbstractSceneElement> messageElements = new ArrayList<>();
        List<MessageArea> messageAreas = new ArrayList<>();
        List<DestroyArea> destroyAreas = new ArrayList<>();
        Map<LifelineModel_V001, Double> headTops = new LinkedHashMap<>();
        Map<LifelineModel_V001, Double> endYs = new LinkedHashMap<>();
        Rectangle2D.Double covered = headsArea(topHeads, lefts);
        double top = headsBottom + FIRST_MESSAGE_GAP;
        double firstTop = top;
        double fragmentFloor = top;
        double lastArrowY = headsBottom;
        PlacedRows placedRows = new PlacedRows();
        double lowestY = headsBottom;
        double overlayBottom = headsBottom;
        FragmentRows fragmentRows = new FragmentRows(fragmentLayouters, centers);
        boolean followsRow = false;
        Deque<Double> arrowsBeforeFragments = new ArrayDeque<>();
        for (TimelineStep step : TimelineStep.of(model)) {
            switch (step.kind) {
                case FRAGMENT_OPEN -> {
                    arrowsBeforeFragments.push(lastArrowY);
                    top = fragmentRows.open(step.fragment, fragmentTopOf(step.fragment, top, followsRow,
                        fragmentFloor, placedRows, fragmentRows));
                    fragmentFloor = top;
                    followsRow = false;
                }
                case OPERAND_OPEN -> {
                    top = fragmentRows.openOperand(top);
                    fragmentFloor = top;
                    followsRow = false;
                }
                case OPERAND_CLOSE -> {
                    top = fragmentRows.closeOperand(step.operand, top);
                    fragmentFloor = top;
                    followsRow = false;
                }
                case FRAGMENT_CLOSE -> {
                    double fragmentBottom = fragmentRows.closeFragment();
                    lowestY = Math.max(lowestY, fragmentBottom);
                    top = fragmentBottom + MESSAGE_GAP;
                    fragmentFloor = fragmentRows.contentTopOfOpenOperand(firstTop);
                    lastArrowY = arrowsBeforeFragments.pop();
                    followsRow = true;
                }
                default -> {
                }
            }
            if (step.kind != TimelineStepKind.EVENT) {
                continue;
            }
            EventModel_V001 element = step.event;
            if (element instanceof DestroyModel_V001 destroy) {
                double y = messageLayouter.arrowY(top, 0, destroy.y);
                double x = centerOf(destroy.lifelineId, centers);
                endYs.put(model.lifelineWithId(destroy.lifelineId), y);
                List<SceneLine> cross = new ArrayList<>();
                messageElements.addAll(destroyLayouter.layout(destroy, x, y, cross));
                destroyAreas.add(new DestroyArea(destroy, x, y, cross));
                Rectangle2D.Double crossBounds = new Rectangle2D.Double(x - END_CROSS_HALF, y - END_CROSS_HALF,
                    2 * END_CROSS_HALF, 2 * END_CROSS_HALF);
                covered = BoxGeometry.union(covered, crossBounds);
                fragmentRows.contain(crossBounds);
                fragmentRows.noteRow(y);
                lowestY = Math.max(lowestY, y);
                lastArrowY = y;
                placedRows.add(x - END_CROSS_HALF, x + END_CROSS_HALF, y);
                top = y + MESSAGE_GAP;
                followsRow = true;
                continue;
            }
            if (!(element instanceof MessageModel_V001 message)) {
                continue;
            }
            double fromX = endX(message, message.fromId, centers);
            double toX = message.kind == MessageKind_V001.CREATE ? constructionEndX(message, centers, heads, model)
                : endX(message, message.toId, centers);
            boolean isOverlay = isOverlay(message);
            double rowTop = rowTopOf(message, isOverlay, fromX, toX, top, fragmentFloor, lastArrowY, placedRows,
                fragmentRows);
            MessageLayout layout = messageLayouter.layout(message, fromX, toX, rowTop);
            double messageBottom = layout.arrivalY();
            double messageTop = rowTop;
            if (message.kind == MessageKind_V001.CREATE) {
                LifelineModel_V001 constructed = model.lifelineWithId(message.toId);
                LifelineHeadLayout head = heads.get(constructed);
                double shift = Math.max(0, top + head.constructionY - layout.arrowY());
                messageTop = rowTop + shift;
                layout = shift > 0 ? messageLayouter.layout(message, fromX, toX, messageTop) : layout;
                double headTop = layout.arrowY() - head.constructionY;
                headTops.put(constructed, headTop);
                covered = BoxGeometry.union(covered, head.coveredAt(lefts.get(constructed), headTop));
                messageBottom = headTop + head.height;
            }
            boolean endsAtMiddle = message.kind.endsAtMiddleOfLifeline();
            double barFromX = ActivationLayouter.arrowEndX(bars, message, true, layout.arrowY(), fromX, toX);
            double barToX = endsAtMiddle ? toX
                : ActivationLayouter.arrowEndX(bars, message, false, layout.arrivalY(), toX, fromX);
            if (barFromX != fromX || barToX != toX) {
                fromX = barFromX;
                toX = barToX;
                layout = messageLayouter.layout(message, fromX, toX, messageTop);
            }
            if (message.kind == MessageKind_V001.DELETE) {
                endYs.put(model.lifelineWithId(message.toId), layout.arrowY());
            }
            messageAreas.add(new MessageArea(message, layout.textArea, layout.path, layout.line, layout.marks));
            messageElements.addAll(layout.elements);
            covered = BoxGeometry.union(covered, layout.bounds);
            if (isOverlay) {
                overlayBottom = Math.max(overlayBottom, layout.arrivalY());
                continue;
            }
            fragmentRows.contain(layout.bounds);
            fragmentRows.noteRow(Math.max(layout.arrivalY(), messageBottom));
            lowestY = Math.max(lowestY, Math.max(layout.arrivalY(), messageBottom));
            lastArrowY = layout.arrivalY();
            placedRows.add(layout.bounds.x, layout.bounds.getMaxX(), layout.arrivalY());
            top = lowestY + MESSAGE_GAP;
            followsRow = true;
        }
        double lifelineBottom = Math.max(Math.max(lowestY, overlayBottom),
            activationLayouter.lowestBottom(model.activations(), messageAreas)) + LIFELINE_TAIL;
        Map<LifelineModel_V001, SceneLine> dashedLines = dashedLinesOf(heads, lefts, headTops, endYs, lifelineBottom);
        List<LifelineArea> lifelineAreas = areas(heads, lefts, headTops, dashedLines);
        List<ActivationArea> activationAreas = activationLayouter.areas(model.activations(), lifelineAreas, messageAreas);

        List<AbstractSceneElement> elements = new ArrayList<>();
        for (FragmentArea fragmentArea : fragmentRows.areas()) {
            elements.addAll(fragmentLayouters.of(fragmentArea.fragment.style).background(fragmentArea));
        }
        dashedLines.forEach((lifeline, dashedLine) -> elements.addAll(lineLayouter.layout(lifeline, dashedLine)));
        covered = BoxGeometry.union(covered, fragmentRows.covered());
        List<ActivationArea> lowestFirst = activationAreas.stream().sorted(Comparator.comparingInt(area -> area.level)).toList();
        for (ActivationArea activationArea : lowestFirst) {
            LifelineModel_V001 lifeline = model.lifelineWithId(activationArea.activation.lifelineId);
            elements.addAll(activationLayouter.layout(activationArea,
                new LifelineColors(lifeline, StereotypeRow.lookOf(lifeline.stereotype, stereotypes))));
            covered = BoxGeometry.union(covered, activationArea.bar);
        }
        for (Map.Entry<LifelineModel_V001, LifelineHeadLayout> head : heads.entrySet()) {
            elements.addAll(head.getValue().placedAt(lefts.get(head.getKey()), headTops.getOrDefault(head.getKey(), 0.0)));
        }
        elements.addAll(messageElements);
        for (FragmentArea fragmentArea : fragmentRows.areas()) {
            elements.addAll(fragmentLayouters.of(fragmentArea.fragment.style).layout(fragmentArea));
        }
        for (FragmentArea fragmentArea : fragmentRows.areas()) {
            elements.addAll(fragmentLayouters.of(fragmentArea.fragment.style).glass(fragmentArea));
        }
        PlacedLinks links = linkPlacer.place(model.links(), covered);
        PlacedNotes notes = notePlacer.place(model.notes(), links.covered);
        PlacedAnchorLines anchorLines = anchorLineLayouter.layout(model.anchorLines(), notes.areas, links.areas, lifelineAreas,
            messageAreas, activationAreas, fragmentRows.areas());
        elements.addAll(anchorLines.elements);
        elements.addAll(notes.elements);
        elements.addAll(links.elements);
        covered = BoxGeometry.union(notes.covered, anchorLines.covered);
        BoxLayerLayout boxLayer = freeBoxes.layout(model.freeBoxes());
        elements.addAll(0, boxLayer.elements);
        covered = BoxGeometry.union(covered, boxLayer.covered);
        if (covered == null) {
            return new SequenceDiagramLayout(new Scene(elements, links.areas, 0, 0, 0, 0), List.of(), List.of(), List.of(), List.of(),
                List.of(), destroyAreas, activationAreas, List.of(), boxLayer.boxes);
        }
        if (!heads.isEmpty()) {
            covered = BoxGeometry.union(covered, new Rectangle2D.Double(covered.x, 0, covered.width, lifelineBottom));
        }
        return new SequenceDiagramLayout(new Scene(elements, links.areas, covered.x, covered.y, covered.width,
                covered.height),
            lifelineAreas, messageAreas, notes.areas, links.areas, anchorLines.areas, destroyAreas, activationAreas,
            fragmentRows.areas(), boxLayer.boxes);
    }

    private Map<String, Double> centersById(Map<LifelineModel_V001, LifelineHeadLayout> heads,
                                            Map<LifelineModel_V001, Double> lefts) {
        Map<String, Double> centers = new LinkedHashMap<>();
        heads.forEach((lifeline, head) -> {
            if (lifeline.id != null) {
                centers.put(lifeline.id, lefts.get(lifeline) + head.width / 2);
            }
        });
        return centers;
    }

    /** @return true for a message which the editor has drawn but not completed yet: it is shown at its y and takes no row,
     * so nothing which is there moves. A create and a delete are never drawn so, they change the heads and the ends. */
    private boolean isOverlay(MessageModel_V001 message) {
        return message.isDraft && message.y != null && message.kind != MessageKind_V001.CREATE
            && message.kind != MessageKind_V001.DELETE;
    }

    /** @return where the text of the message starts. A draft stands exactly at its y. A message which the user has put at
     * a y stands there, or as high as its text stays clear of the rows it could touch and of the fragments, and not above
     * the row before it; the fragments which are closed stand in its way only where it reaches under their boxes, so a
     * message beside a fragment may stand at the height of it. Any other message flows: below the one before it by the
     * usual distance. */
    private double rowTopOf(MessageModel_V001 message, boolean isOverlay, double fromX, double toX, double top,
                            double fragmentFloor, double lastArrowY, PlacedRows placedRows,
                            FragmentRows fragmentRows) {
        if (isOverlay) {
            return messageLayouter.rowTopAt(message);
        }
        if (message.y == null || message.kind == MessageKind_V001.CREATE) {
            return messageLayouter.rowTop(message, top);
        }
        Rectangle2D.Double reach = messageLayouter.layout(message, fromX, toX, top).bounds;
        double textToArrow = messageLayouter.textToArrow(message);
        double floor = Math.max(fragmentFloor, fragmentRows.floorBelowClosedOverlapping(reach.x, reach.getMaxX()));
        double highest = Math.max(placedRows.highestArrow(reach.x, reach.getMaxX(), textToArrow,
            lastArrowY), floor + textToArrow);
        return Math.max(message.y, highest) - textToArrow;
    }

    /** @return the y below which the top of a fragment must stand: a fragment without a y of its own flows below the
     * row before it. One which has a y stands there, or below the lowest closed fragment, or below the rows which
     * could touch its box, so a message which stands beside it, at least a gap away, doesn't push it, also if the
     * message stands lower than its top and comes before it in the source. */
    private double fragmentTopOf(FragmentModel_V001 fragment, double top, boolean followsRow, double fragmentFloor,
                                 PlacedRows placedRows, FragmentRows fragmentRows) {
        if (fragment.y == null) {
            return followsRow ? top + FRAGMENT_TOP_GAP : top;
        }
        double[] span = fragmentRows.leastSpanOf(fragment);
        double belowMessages = placedRows.floorBelow(span[0] - FRAGMENT_TOP_GAP, span[1] + FRAGMENT_TOP_GAP,
            FRAGMENT_TOP_GAP);
        double belowFragments = fragmentRows.lowestClosedBottomOverlapping(span[0], span[1]) + MESSAGE_GAP
            + FRAGMENT_TOP_GAP;
        return Math.max(fragmentFloor, Math.max(belowMessages, belowFragments));
    }

    private double centerOf(String lifelineId, Map<String, Double> centers) {
        Double center = centers.get(lifelineId);
        if (center == null) {
            throw new IllegalArgumentException("The diagram has no lifeline with the ID " + lifelineId
                + ", a message refers to it");
        }
        return center;
    }

    /** The x of an end of the message: the middle of its lifeline, or for the open end of a lost or found message the
     * middle of its dot, which stands where the message says or right of the lifeline at the other end. */
    private double endX(MessageModel_V001 message, String lifelineId, Map<String, Double> centers) {
        if (lifelineId != null) {
            return centerOf(lifelineId, centers);
        }
        if (message.openEndX != null) {
            return message.openEndX;
        }
        String otherId = message.isFound() ? message.toId : message.fromId;
        return centerOf(otherId, centers) + OPEN_END_DISTANCE;
    }

    /** The x where a create ends: the side of the head of the lifeline which faces the lifeline it starts at. */
    private double constructionEndX(MessageModel_V001 message, Map<String, Double> centers,
                                    Map<LifelineModel_V001, LifelineHeadLayout> heads, SequenceDiagramModel_V001 model) {
        double fromCenter = centerOf(message.fromId, centers);
        double toCenter = centerOf(message.toId, centers);
        double reach = heads.get(model.lifelineWithId(message.toId)).constructionReach;
        return fromCenter < toCenter ? toCenter - reach : toCenter + reach;
    }

    /** The heads which stand at the top: all but those of lifelines which a create constructs further down. */
    private Map<LifelineModel_V001, LifelineHeadLayout> withoutConstructed(
        Map<LifelineModel_V001, LifelineHeadLayout> heads, SequenceDiagramModel_V001 model) {
        Set<String> constructedIds = new HashSet<>();
        for (MessageModel_V001 message : model.messages()) {
            if (message.kind == MessageKind_V001.CREATE) {
                constructedIds.add(message.toId);
            }
        }
        Map<LifelineModel_V001, LifelineHeadLayout> topHeads = new LinkedHashMap<>(heads);
        topHeads.keySet().removeIf(lifeline -> constructedIds.contains(lifeline.id));
        return topHeads;
    }

    private Rectangle2D.Double headsArea(Map<LifelineModel_V001, LifelineHeadLayout> heads,
                                         Map<LifelineModel_V001, Double> lefts) {
        Rectangle2D.Double area = null;
        for (Map.Entry<LifelineModel_V001, LifelineHeadLayout> head : heads.entrySet()) {
            area = BoxGeometry.union(area, head.getValue().coveredAt(lefts.get(head.getKey()), 0));
        }
        return area;
    }

    private List<LifelineArea> areas(Map<LifelineModel_V001, LifelineHeadLayout> heads, Map<LifelineModel_V001, Double> lefts,
                                     Map<LifelineModel_V001, Double> headTops,
                                     Map<LifelineModel_V001, SceneLine> dashedLines) {
        List<LifelineArea> areas = new ArrayList<>();
        heads.forEach((lifeline, head) -> {
            double left = lefts.get(lifeline);
            double headTop = headTops.getOrDefault(lifeline, 0.0);
            SceneLine dashedLine = dashedLines.get(lifeline);
            areas.add(new LifelineArea(lifeline, new Rectangle2D.Double(left, headTop, head.width, head.height),
                head.stereotypeRowAt(left, headTop), head.stereotypeTextAt(left, headTop), head.nameTextAt(left, headTop),
                head.typeTextAt(left, headTop),
                head.taggedValueRowsAt(left, headTop), dashedLine.y2, dashedLine));
        });
        return areas;
    }

    /** The dashed lines: from the bottom of the head to the end of the lifeline, which is the X of a delete if it has one. */
    private Map<LifelineModel_V001, SceneLine> dashedLinesOf(Map<LifelineModel_V001, LifelineHeadLayout> heads,
                                                             Map<LifelineModel_V001, Double> lefts,
                                                             Map<LifelineModel_V001, Double> headTops,
                                                             Map<LifelineModel_V001, Double> endYs, double bottom) {
        Map<LifelineModel_V001, SceneLine> lines = new LinkedHashMap<>();
        heads.forEach((lifeline, head) -> lines.put(lifeline, lineLayouter.dashedLine(lifeline,
            lefts.get(lifeline) + head.width / 2, headTops.getOrDefault(lifeline, 0.0) + head.height,
            endYs.getOrDefault(lifeline, bottom))));
        return lines;
    }
}
