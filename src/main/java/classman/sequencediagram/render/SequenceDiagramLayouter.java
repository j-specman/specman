package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.BoxGeometry;
import classman.common.render.ChangeColors;
import classman.common.render.ChangePalette;
import classman.common.render.FontLayouters;
import classman.common.render.Scene;
import classman.common.render.SceneLine;
import classman.common.render.StereotypeResolver;
import classman.common.render.TextFont;
import classman.common.render.TextMeasurer;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.DestroyModel_V001;
import classman.sequencediagram.model.v001.EventModel_V001;
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static classman.sequencediagram.render.SequenceDiagramStyle.END_CROSS_HALF;
import static classman.sequencediagram.render.SequenceDiagramStyle.FIRST_MESSAGE_GAP;
import static classman.sequencediagram.render.SequenceDiagramStyle.LIFELINE_TAIL;
import static classman.sequencediagram.render.SequenceDiagramStyle.MESSAGE_GAP;
import static classman.sequencediagram.render.SequenceDiagramStyle.OPEN_END_DISTANCE;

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
    private final FragmentLayouter fragmentLayouter;
    private final NotePlacer notePlacer;
    private final AnchorLineLayouter anchorLineLayouter;
    private final LifelinePlacer placer = new LifelinePlacer();

    /** Lays out diagrams whose change marks all get the color for unknown change sets. */
    public SequenceDiagramLayouter(TextMeasurer measurer) {
        this(measurer, ChangeColors.NONE);
    }

    public SequenceDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors) {
        this(measurer, changeColors, StereotypeResolver.NONE);
    }

    /** @param stereotypes tells what a stereotype looks like which refers to a configuration of the host */
    public SequenceDiagramLayouter(TextMeasurer measurer, ChangeColors changeColors, StereotypeResolver stereotypes) {
        TextMeasurer fontMeasurer = measurer.forFont(TextFont.DEFAULT);
        ChangePalette palette = new ChangePalette(changeColors);
        this.headLayouters = new FontLayouters<>(measurer,
            (headMeasurer, font) -> new LifelineHeadLayouter(headMeasurer, font, palette, stereotypes));
        this.lineLayouter = new LifelineLineLayouter(palette);
        this.destroyLayouter = new DestroyLayouter(palette);
        this.messageLayouter = new MessageLayouter(fontMeasurer, TextFont.DEFAULT, palette);
        this.activationLayouter = new ActivationLayouter(palette);
        this.fragmentLayouter = new FragmentLayouter(fontMeasurer, TextFont.DEFAULT, palette);
        this.notePlacer = new NotePlacer(measurer, palette);
        this.anchorLineLayouter = new AnchorLineLayouter(palette);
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
        checkBarReferences(model);
        SequenceDiagramLayout withoutBars = laidOut(model, List.of());
        if (withoutBars.activationAreas.isEmpty()) {
            return withoutBars;
        }
        return laidOut(model, withoutBars.activationAreas);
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
        Set<String> started = new HashSet<>();
        Set<String> ended = new HashSet<>();
        Map<LifelineModel_V001, Double> endYs = new LinkedHashMap<>();
        Rectangle2D.Double covered = headsArea(topHeads, lefts);
        double top = headsBottom + FIRST_MESSAGE_GAP;
        double lowestY = headsBottom;
        FragmentRows fragmentRows = new FragmentRows(fragmentLayouter, centers);
        for (TimelineStep step : TimelineStep.of(model)) {
            switch (step.kind) {
                case FRAGMENT_OPEN -> top = fragmentRows.open(step.fragment, top);
                case OPERAND_OPEN -> top = fragmentRows.openOperand(top);
                case OPERAND_CLOSE -> top = fragmentRows.closeOperand(step.operand, top);
                case FRAGMENT_CLOSE -> {
                    double fragmentBottom = fragmentRows.closeFragment();
                    lowestY = Math.max(lowestY, fragmentBottom);
                    top = fragmentBottom + MESSAGE_GAP;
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
                checkOrder(destroy.lifelineId, started, ended);
                ended.add(destroy.lifelineId);
                endYs.put(model.lifelineWithId(destroy.lifelineId), y);
                List<SceneLine> cross = new ArrayList<>();
                messageElements.addAll(destroyLayouter.layout(destroy, x, y, cross));
                destroyAreas.add(new DestroyArea(destroy, x, y, cross));
                Rectangle2D.Double crossBounds = new Rectangle2D.Double(x - END_CROSS_HALF, y - END_CROSS_HALF,
                    2 * END_CROSS_HALF, 2 * END_CROSS_HALF);
                covered = BoxGeometry.union(covered, crossBounds);
                fragmentRows.contain(crossBounds);
                lowestY = y;
                top = y + MESSAGE_GAP;
                continue;
            }
            if (!(element instanceof MessageModel_V001 message)) {
                continue;
            }
            checkSelfKind(message);
            checkOrder(message, started, ended);
            double fromX = endX(message, message.fromId, centers);
            double toX = message.kind == MessageKind_V001.CREATE ? constructionEndX(message, centers, heads, model)
                : endX(message, message.toId, centers);
            double rowTop = messageLayouter.rowTop(message, top);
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
            fragmentRows.contain(layout.bounds);
            lowestY = Math.max(layout.arrivalY(), messageBottom);
            top = lowestY + MESSAGE_GAP;
        }
        double lifelineBottom = Math.max(lowestY, activationLayouter.lowestBottom(model.activations(), messageAreas))
            + LIFELINE_TAIL;
        Map<LifelineModel_V001, SceneLine> dashedLines = dashedLinesOf(heads, lefts, headTops, endYs, lifelineBottom);
        List<LifelineArea> lifelineAreas = areas(heads, lefts, headTops, dashedLines);
        List<ActivationArea> activationAreas = activationLayouter.areas(model.activations(), lifelineAreas, messageAreas);

        List<AbstractSceneElement> elements = new ArrayList<>();
        for (FragmentArea fragmentArea : fragmentRows.areas()) {
            elements.addAll(fragmentLayouter.background(fragmentArea));
        }
        dashedLines.forEach((lifeline, dashedLine) -> elements.addAll(lineLayouter.layout(lifeline, dashedLine)));
        covered = BoxGeometry.union(covered, fragmentRows.covered());
        List<ActivationArea> lowestFirst = activationAreas.stream().sorted(Comparator.comparingInt(area -> area.level)).toList();
        for (ActivationArea activationArea : lowestFirst) {
            elements.addAll(activationLayouter.layout(activationArea));
            covered = BoxGeometry.union(covered, activationArea.bar);
        }
        for (Map.Entry<LifelineModel_V001, LifelineHeadLayout> head : heads.entrySet()) {
            elements.addAll(head.getValue().placedAt(lefts.get(head.getKey()), headTops.getOrDefault(head.getKey(), 0.0)));
        }
        elements.addAll(messageElements);
        for (FragmentArea fragmentArea : fragmentRows.areas()) {
            elements.addAll(fragmentLayouter.layout(fragmentArea));
        }
        for (FragmentArea fragmentArea : fragmentRows.areas()) {
            elements.addAll(fragmentLayouter.glass(fragmentArea));
        }
        PlacedNotes notes = notePlacer.place(model.notes(), covered);
        PlacedAnchorLines anchorLines = anchorLineLayouter.layout(model.anchorLines(), notes.areas, lifelineAreas,
            messageAreas);
        elements.addAll(anchorLines.elements);
        elements.addAll(notes.elements);
        covered = BoxGeometry.union(notes.covered, anchorLines.covered);
        if (covered == null) {
            return new SequenceDiagramLayout(new Scene(elements, 0, 0, 0, 0), List.of(), List.of(), List.of(),
                List.of(), destroyAreas, activationAreas, List.of());
        }
        if (!heads.isEmpty()) {
            covered = BoxGeometry.union(covered, new Rectangle2D.Double(covered.x, 0, covered.width, lifelineBottom));
        }
        return new SequenceDiagramLayout(new Scene(elements, covered.x, covered.y, covered.width, covered.height),
            lifelineAreas, messageAreas, notes.areas, anchorLines.areas, destroyAreas, activationAreas,
            fragmentRows.areas());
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

    private void checkSelfKind(MessageModel_V001 message) {
        if (message.isSelf() && !message.kind.canBeSelfMessage()) {
            throw new IllegalArgumentException("A " + message.kind.keyword + " from the lifeline " + message.fromId
                + " to itself isn't possible, only a message or an async can leave a lifeline and come back to it");
        }
    }

    /** An end of a message which names its activation: the activation must exist and stand on the lifeline of that end.
     * A lost or found end and the end of a create or a delete have no activation. */
    private void checkBarReferences(SequenceDiagramModel_V001 model) {
        for (MessageModel_V001 message : model.messages()) {
            checkBarReference(model, message, message.fromActivationId, message.fromId, true);
            checkBarReference(model, message, message.toActivationId, message.toId, !message.kind.endsAtMiddleOfLifeline());
        }
    }

    private void checkBarReference(SequenceDiagramModel_V001 model, MessageModel_V001 message, String barId,
                                   String lifelineId, boolean canHaveBar) {
        if (barId == null) {
            return;
        }
        if (lifelineId == null || !canHaveBar) {
            throw new IllegalArgumentException("A " + message.kind.keyword + " names the activation " + barId
                + " at an end which has no activation: the dot of a lost or found message, or the end of a create or a delete");
        }
        for (ActivationModel_V001 activation : model.activations()) {
            if (barId.equals(activation.id)) {
                if (!lifelineId.equals(activation.lifelineId)) {
                    throw new IllegalArgumentException("The activation " + barId + " stands on the lifeline "
                        + activation.lifelineId + ", but a " + message.kind.keyword + " names it at its end on the lifeline "
                        + lifelineId);
                }
                return;
            }
        }
        throw new IllegalArgumentException("The diagram has no activation with the ID " + barId
            + ", a message refers to it");
    }

    /** A create must be the first message which touches its lifeline, which also rules out a second create. A delete
     * must be the last, so no message may touch a lifeline which a delete has destroyed. */
    private void checkOrder(MessageModel_V001 message, Set<String> started, Set<String> ended) {
        if (message.kind == MessageKind_V001.CREATE && started.contains(message.toId)) {
            throw new IllegalArgumentException("The lifeline " + message.toId
                + " is constructed by a create, but an earlier message touches it");
        }
        for (String lifelineId : new String[] {message.fromId, message.toId}) {
            if (lifelineId != null) {
                checkOrder(lifelineId, started, ended);
            }
        }
        if (message.kind == MessageKind_V001.DELETE) {
            ended.add(message.toId);
        }
    }

    /** A lifeline can't be touched after it has ended. */
    private void checkOrder(String lifelineId, Set<String> started, Set<String> ended) {
        if (ended.contains(lifelineId)) {
            throw new IllegalArgumentException("The lifeline " + lifelineId
                + " is destroyed by a delete or destroy, but a later event touches it");
        }
        started.add(lifelineId);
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
                head.stereotypeRowAt(left, headTop), head.stereotypeTextAt(left, headTop),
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
