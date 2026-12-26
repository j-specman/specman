package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.AbstractSceneElement;
import classman.diagram.common.render.ChangeFrame;
import classman.diagram.common.render.ChangePalette;
import classman.diagram.common.render.SceneRectangle;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_NESTING_SHIFT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_MIN_HEIGHT;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_OVERHANG_TOP;
import static classman.diagram.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_WIDTH;

/** Lays out the bars of the activations. A bar stands on its lifeline from a little above the arrow of the message which
 * starts it to some way below the arrow of the message which ends it, which may be the same message, or to the end of
 * the lifeline. The messages needn't touch the lifeline, they only give the rows. A bar which overlaps another bar of its
 * lifeline stands right of it, by half a bar width for each bar it overlaps on its way there. An added or removed
 * activation gets a frame, a removed one is veiled. */
final class ActivationLayouter {
    private final ChangePalette palette;

    ActivationLayouter(ChangePalette palette) {
        this.palette = palette;
    }

    /** @return the areas of the activations in the order of the source
     * @throws IllegalArgumentException if an activation refers to an ID which no lifeline or message has, or ends before
     * it starts */
    List<ActivationArea> areas(List<ActivationModel_V001> activations, List<LifelineArea> lifelines,
                               List<MessageArea> messages) {
        List<ActivationArea> unshifted = new ArrayList<>();
        for (ActivationModel_V001 activation : activations) {
            unshifted.add(unshiftedArea(activation, lifelines, messages));
        }
        Map<ActivationArea, Integer> levels = levelsOf(unshifted);
        List<ActivationArea> areas = new ArrayList<>();
        for (ActivationArea area : unshifted) {
            areas.add(shifted(area, levels.get(area)));
        }
        return areas;
    }

    /** @param bars the bars of the diagram
     * @param message the message
     * @param atStart true for the start of its arrow, false for the end
     * @param y the y of the end of the arrow: {@link MessageArea#yOf}
     * @param middleX the x of the middle of the end
     * @param otherX the x of the other end of the arrow
     * @return the x where the end of the arrow stands: the middle, or the border of a bar which faces the other end, see
     * {@link #barAt}. The arrow may cross bars of lower levels to reach it. */
    static double arrowEndX(List<ActivationArea> bars, MessageModel_V001 message, boolean atStart, double y,
                            double middleX, double otherX) {
        ActivationArea meeting = barAt(bars, message, atStart, y);
        if (meeting == null) {
            return middleX;
        }
        return otherX < middleX ? meeting.bar.x : meeting.bar.getMaxX();
    }

    /** @return the bar which the start or the end of the arrow of the message hangs at: the bar which the message names
     * (its {@code fromActivationId} or {@code toActivationId}), else the bar which the message starts or ends, of several the innermost
     * one, else the innermost bar which is there at the y of the arrow; null if there is none */
    static ActivationArea barAt(List<ActivationArea> bars, MessageModel_V001 message, boolean atStart, double y) {
        String lifelineId = atStart ? message.fromId : message.toId;
        String namedBarId = atStart ? message.fromActivationId : message.toActivationId;
        ActivationArea own = null;
        ActivationArea covering = null;
        for (ActivationArea area : bars) {
            if (namedBarId != null) {
                if (namedBarId.equals(area.activation.id)) {
                    return area;
                }
                continue;
            }
            if (!area.activation.lifelineId.equals(lifelineId)) {
                continue;
            }
            if (isOwn(area.activation, message, atStart)) {
                own = innermost(own, area);
            }
            if (y >= area.bar.y && y <= area.bar.getMaxY()) {
                covering = innermost(covering, area);
            }
        }
        return own != null ? own : covering;
    }

    /** @return true if the message starts or ends the activation, at the end of the message which the activation sits at.
     * A self message leaves one bar and comes back to another: an activation it starts is at its arrival, an activation
     * it ends is at its departure, unless it both starts and ends it, which is the arrival. */
    private static boolean isOwn(ActivationModel_V001 activation, MessageModel_V001 message, boolean atStart) {
        if (message.id == null) {
            return false;
        }
        boolean isStart = message.id.equals(activation.fromId);
        boolean isEnd = message.id.equals(activation.toId);
        if (!message.isSelf()) {
            return isStart || isEnd;
        }
        return atStart ? isEnd && !isStart : isStart;
    }

    private static ActivationArea innermost(ActivationArea known, ActivationArea other) {
        return known == null || other.level > known.level ? other : known;
    }

    /** @param colors the colors of the lifeline the bar stands on: it has those of the head */
    List<AbstractSceneElement> layout(ActivationArea area, LifelineColors colors) {
        Rectangle2D.Double bar = area.bar;
        boolean isRemoved = area.activation.isRemoved();
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (area.activation.change != null) {
            elements.add(ChangeFrame.of(bar.width, bar.height, palette.strong(area.activation.change.changeSet))
                .translated(bar.x, bar.y));
        }
        elements.add(new SceneRectangle(bar.x, bar.y, bar.width, bar.height, colors.barFill(isRemoved),
            colors.barStroke(isRemoved)));
        return elements;
    }

    /** @return the y below which no bar reaches, when none is cut off at the end of its lifeline and one without an end
     * message counts as a short one; negative infinity if there is no activation. The lifelines end a stretch below it,
     * so that there is room to add messages under the lowest bar.
     * @throws IllegalArgumentException if an activation refers to a message which the diagram doesn't have */
    double lowestBottom(List<ActivationModel_V001> activations, List<MessageArea> messages) {
        double lowest = Double.NEGATIVE_INFINITY;
        for (ActivationModel_V001 activation : activations) {
            double top = messages.get(indexOfMessage(activation, activation.fromId, messages)).arrivalY
                - ACTIVATION_OVERHANG_TOP;
            lowest = Math.max(lowest, bottomOf(activation, top, messages));
        }
        return lowest;
    }

    /** The bottom of a bar starting at the top, if it isn't cut off at the end of its lifeline: below the arrow of its last
     * message, but not lower than the least height of a bar requires, plus its extension; without an end message just
     * that least height. */
    private double bottomOf(ActivationModel_V001 activation, double top, List<MessageArea> messages) {
        double leastBottom = top + ACTIVATION_MIN_HEIGHT;
        if (activation.toId == null) {
            return leastBottom;
        }
        MessageArea end = messages.get(indexOfMessage(activation, activation.toId, messages));
        double endArrowY = reachesArrival(activation, end.message) ? end.arrivalY : end.arrowY;
        return ActivationArea.bottomEndingAt(top, endArrowY) + activation.extension;
    }

    /** @return true if the bar has to reach the arrowhead of its end message, which comes back lower: the message starts
     * the bar as well, or it is an async self message, which arrives at the bar it left */
    private static boolean reachesArrival(ActivationModel_V001 activation, MessageModel_V001 end) {
        if (activation.toId.equals(activation.fromId)) {
            return true;
        }
        boolean isNamedElsewhere = end.toActivationId != null && !end.toActivationId.equals(activation.id);
        return end.isSelf() && end.kind == MessageKind_V001.ASYNC && !isNamedElsewhere;
    }

    /** The bar on the lifeline itself, whatever it overlaps: from a little above the arrow of the first message to a little
     * below the arrow of the last one, or down to the end of the lifeline. It never reaches out of the line of the
     * lifeline, which starts below its head and ends at its X. A bar which would have no room there, as at the head
     * which a create constructs, is flat. */
    private ActivationArea unshiftedArea(ActivationModel_V001 activation, List<LifelineArea> lifelines,
                                         List<MessageArea> messages) {
        LifelineArea lifeline = lifelineOf(activation, lifelines);
        int startIndex = indexOfMessage(activation, activation.fromId, messages);
        double top = Math.max(messages.get(startIndex).arrivalY - ACTIVATION_OVERHANG_TOP, lifeline.line.y1);
        double bottom = lifeline.lineBottom;
        if (activation.toId != null) {
            if (indexOfMessage(activation, activation.toId, messages) < startIndex) {
                throw new IllegalArgumentException("The activation of the lifeline " + activation.lifelineId
                    + " ends at the message " + activation.toId + ", which comes before the message "
                    + activation.fromId + " where it starts");
            }
            bottom = Math.min(bottomOf(activation, top, messages), lifeline.lineBottom);
        }
        Rectangle2D.Double bar = new Rectangle2D.Double(lifeline.centerX() - ACTIVATION_WIDTH / 2, top, ACTIVATION_WIDTH,
            Math.max(0, bottom - top));
        return new ActivationArea(activation, bar, 0);
    }

    private LifelineArea lifelineOf(ActivationModel_V001 activation, List<LifelineArea> lifelines) {
        for (LifelineArea lifeline : lifelines) {
            if (activation.lifelineId.equals(lifeline.lifeline.id)) {
                return lifeline;
            }
        }
        throw new IllegalArgumentException("The diagram has no lifeline with the ID " + activation.lifelineId
            + ", an activation refers to it");
    }

    private int indexOfMessage(ActivationModel_V001 activation, String messageId, List<MessageArea> messages) {
        for (int i = 0; i < messages.size(); i++) {
            if (messageId.equals(messages.get(i).message.id)) {
                return i;
            }
        }
        throw new IllegalArgumentException("The diagram has no message with the ID " + messageId
            + ", an activation of the lifeline " + activation.lifelineId + " refers to it");
    }

    /** The lowest level which no bar has that overlaps the bar and starts before it, for each bar, taken by start. */
    private Map<ActivationArea, Integer> levelsOf(List<ActivationArea> areas) {
        List<ActivationArea> byStart = new ArrayList<>(areas);
        byStart.sort(Comparator.comparingDouble(area -> area.bar.y));
        Map<ActivationArea, Integer> levels = new IdentityHashMap<>();
        for (ActivationArea area : byStart) {
            Set<Integer> taken = new HashSet<>();
            levels.forEach((placed, level) -> {
                if (overlaps(placed, area)) {
                    taken.add(level);
                }
            });
            int level = 0;
            while (taken.contains(level)) {
                level++;
            }
            levels.put(area, level);
        }
        return levels;
    }

    /** @return true if the bar which starts earlier is still there where the later one starts, on the same lifeline */
    private boolean overlaps(ActivationArea earlier, ActivationArea later) {
        return earlier.activation.lifelineId.equals(later.activation.lifelineId)
            && earlier.bar.getMaxY() > later.bar.y;
    }

    private ActivationArea shifted(ActivationArea area, int level) {
        Rectangle2D.Double bar = area.bar;
        return new ActivationArea(area.activation, new Rectangle2D.Double(bar.x + level * ACTIVATION_NESTING_SHIFT, bar.y,
            bar.width, bar.height), level);
    }
}
