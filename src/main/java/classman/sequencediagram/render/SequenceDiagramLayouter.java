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
import classman.sequencediagram.model.v001.LifelineModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;
import classman.sequencediagram.model.v001.SequenceDiagramModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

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
    private final MessageLayouter messageLayouter;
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
        this.messageLayouter = new MessageLayouter(fontMeasurer, TextFont.DEFAULT, palette);
        this.notePlacer = new NotePlacer(measurer, palette);
        this.anchorLineLayouter = new AnchorLineLayouter(palette);
    }

    /** @return the scene of the diagram */
    public Scene layout(SequenceDiagramModel_V001 model) {
        return laidOut(model).scene;
    }

    /** @return the scene of the diagram and where its lifelines are
     * @throws IllegalArgumentException if a message refers to an ID which no lifeline has, or starts and ends at the
     * same lifeline, which isn't supported yet, or an anchor line starts at an ID which no note has or leads to an ID
     * which no lifeline or message has */
    public SequenceDiagramLayout laidOut(SequenceDiagramModel_V001 model) {
        Map<LifelineModel_V001, LifelineHeadLayout> heads = new LinkedHashMap<>();
        for (LifelineModel_V001 lifeline : model.lifelines()) {
            heads.put(lifeline, headLayouters.of(lifeline.style).layout(lifeline));
        }
        Map<LifelineModel_V001, Double> lefts = placer.leftsOf(heads);
        Map<String, Double> centers = centersById(heads, lefts);
        double headsBottom = heads.values().stream().mapToDouble(head -> head.height).max().orElse(0);

        List<AbstractSceneElement> messageElements = new ArrayList<>();
        List<MessageArea> messageAreas = new ArrayList<>();
        Rectangle2D.Double covered = headsArea(heads, lefts);
        double top = headsBottom + FIRST_MESSAGE_GAP;
        double lastArrowY = headsBottom;
        for (MessageModel_V001 message : model.messages()) {
            checkNoSelfCall(message);
            double fromX = endX(message, message.fromId, centers);
            double toX = endX(message, message.toId, centers);
            MessageLayout layout = messageLayouter.layout(message, fromX, toX, top);
            messageAreas.add(new MessageArea(message, layout.textArea, fromX, toX, layout.arrowY, layout.line, layout.marks));
            messageElements.addAll(layout.elements);
            covered = BoxGeometry.union(covered, layout.bounds);
            top = layout.arrowY + MESSAGE_GAP;
            lastArrowY = layout.arrowY;
        }
        double lifelineBottom = lastArrowY + LIFELINE_TAIL;
        Map<LifelineModel_V001, SceneLine> dashedLines = dashedLinesOf(heads, lefts, lifelineBottom);

        List<AbstractSceneElement> elements = new ArrayList<>();
        dashedLines.forEach((lifeline, dashedLine) -> elements.addAll(lineLayouter.layout(lifeline, dashedLine)));
        for (Map.Entry<LifelineModel_V001, LifelineHeadLayout> head : heads.entrySet()) {
            elements.addAll(head.getValue().placedAt(lefts.get(head.getKey()), 0));
        }
        elements.addAll(messageElements);
        PlacedNotes notes = notePlacer.place(model.notes(), covered);
        List<LifelineArea> lifelineAreas = areas(heads, lefts, lifelineBottom, dashedLines);
        PlacedAnchorLines anchorLines = anchorLineLayouter.layout(model.anchorLines(), notes.areas, lifelineAreas,
            messageAreas);
        elements.addAll(anchorLines.elements);
        elements.addAll(notes.elements);
        covered = BoxGeometry.union(notes.covered, anchorLines.covered);
        if (covered == null) {
            return new SequenceDiagramLayout(new Scene(elements, 0, 0, 0, 0), List.of(), List.of(), List.of(),
                List.of());
        }
        if (!heads.isEmpty()) {
            covered = BoxGeometry.union(covered, new Rectangle2D.Double(covered.x, 0, covered.width, lifelineBottom));
        }
        return new SequenceDiagramLayout(new Scene(elements, covered.x, covered.y, covered.width, covered.height),
            lifelineAreas, messageAreas, notes.areas, anchorLines.areas);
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

    private void checkNoSelfCall(MessageModel_V001 message) {
        if (message.fromId != null && message.fromId.equals(message.toId)) {
            throw new IllegalArgumentException("A message from the lifeline " + message.fromId
                + " to itself isn't supported yet");
        }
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
                                     double lifelineBottom, Map<LifelineModel_V001, SceneLine> dashedLines) {
        List<LifelineArea> areas = new ArrayList<>();
        heads.forEach((lifeline, head) -> areas.add(new LifelineArea(lifeline,
            new Rectangle2D.Double(lefts.get(lifeline), 0, head.width, head.height),
            head.stereotypeRowAt(lefts.get(lifeline), 0), head.stereotypeTextAt(lefts.get(lifeline), 0),
            head.taggedValueRowsAt(lefts.get(lifeline), 0),
            lifelineBottom, dashedLines.get(lifeline))));
        return areas;
    }

    private Map<LifelineModel_V001, SceneLine> dashedLinesOf(Map<LifelineModel_V001, LifelineHeadLayout> heads,
                                                             Map<LifelineModel_V001, Double> lefts, double bottom) {
        Map<LifelineModel_V001, SceneLine> lines = new LinkedHashMap<>();
        heads.forEach((lifeline, head) -> lines.put(lifeline,
            lineLayouter.dashedLine(lifeline, lefts.get(lifeline) + head.width / 2, head.height, bottom)));
        return lines;
    }
}
