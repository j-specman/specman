package classman.sequencediagram.render;

import classman.common.render.AbstractSceneElement;
import classman.common.render.ChangeFrame;
import classman.common.render.ChangePalette;
import classman.common.render.SceneRectangle;
import classman.common.render.StyleColors;
import classman.sequencediagram.model.v001.ActivationModel_V001;
import classman.sequencediagram.model.v001.MessageModel_V001;

import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static classman.common.render.DiagramStyle.STROKE;
import static classman.common.render.DiagramStyle.VEILED_STROKE;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_FILL;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_NESTING_SHIFT;
import static classman.sequencediagram.render.SequenceDiagramStyle.ACTIVATION_WIDTH;

/** Lays out the bars of the activations. A bar stands on its lifeline from the arrow of the message which starts it to
 * the arrow of the message which ends it, or to the end of the lifeline. A bar which overlaps another bar of its
 * lifeline stands right of it, by half a bar width for each bar it overlaps on its way there. An added or removed
 * activation gets a frame, a removed one is veiled. */
final class ActivationLayouter {
    private final ChangePalette palette;

    ActivationLayouter(ChangePalette palette) {
        this.palette = palette;
    }

    /** @return the areas of the activations in the order of the source
     * @throws IllegalArgumentException if an activation refers to an ID which no lifeline or message has, to a message
     * which doesn't touch its lifeline, or ends before it starts */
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
     * @param messageId the ID of the message, null if it has none
     * @param lifelineId the lifeline the end is at, null for the dot of a lost or found message
     * @param y the y of the arrow
     * @param middleX the x of the middle of the end
     * @param otherX the x of the other end of the arrow
     * @return the x where the end of the arrow stands: the middle, or the border of a bar which faces the other end.
     * That is the bar which the message starts or ends, of several the innermost one, else the innermost bar which is
     * there at the y of the arrow. The arrow may cross bars of lower levels to reach it. */
    static double arrowEndX(List<ActivationArea> bars, String messageId, String lifelineId, double y, double middleX,
                            double otherX) {
        ActivationArea own = null;
        ActivationArea covering = null;
        for (ActivationArea area : bars) {
            if (!area.activation.lifelineId.equals(lifelineId)) {
                continue;
            }
            if (messageId != null && (messageId.equals(area.activation.fromId) || messageId.equals(area.activation.toId))) {
                own = innermost(own, area);
            }
            if (y >= area.bar.y && y <= area.bar.getMaxY()) {
                covering = innermost(covering, area);
            }
        }
        ActivationArea meeting = own != null ? own : covering;
        if (meeting == null) {
            return middleX;
        }
        return otherX < middleX ? meeting.bar.x : meeting.bar.getMaxX();
    }

    private static ActivationArea innermost(ActivationArea known, ActivationArea other) {
        return known == null || other.level > known.level ? other : known;
    }

    List<AbstractSceneElement> layout(ActivationArea area) {
        Rectangle2D.Double bar = area.bar;
        boolean isRemoved = area.activation.isRemoved();
        StyleColors colors = new StyleColors(null, null, null, ACTIVATION_FILL, STROKE, VEILED_STROKE);
        List<AbstractSceneElement> elements = new ArrayList<>();
        if (area.activation.change != null) {
            elements.add(ChangeFrame.of(bar.width, bar.height, palette.strong(area.activation.change.changeSet))
                .translated(bar.x, bar.y));
        }
        elements.add(new SceneRectangle(bar.x, bar.y, bar.width, bar.height, colors.fill(isRemoved),
            colors.line(isRemoved)));
        return elements;
    }

    /** The bar on the lifeline itself, whatever it overlaps. */
    private ActivationArea unshiftedArea(ActivationModel_V001 activation, List<LifelineArea> lifelines,
                                         List<MessageArea> messages) {
        LifelineArea lifeline = lifelineOf(activation, lifelines);
        int startIndex = indexOfMessage(activation, activation.fromId, messages);
        double top = messages.get(startIndex).arrowY;
        double bottom = lifeline.lineBottom;
        if (activation.toId != null) {
            int endIndex = indexOfMessage(activation, activation.toId, messages);
            if (endIndex <= startIndex) {
                throw new IllegalArgumentException("The activation of the lifeline " + activation.lifelineId
                    + " ends at the message " + activation.toId + ", which doesn't come after the message "
                    + activation.fromId + " where it starts");
            }
            bottom = messages.get(endIndex).arrowY;
        }
        Rectangle2D.Double bar = new Rectangle2D.Double(lifeline.centerX() - ACTIVATION_WIDTH / 2, top, ACTIVATION_WIDTH,
            bottom - top);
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
            MessageModel_V001 message = messages.get(i).message;
            if (messageId.equals(message.id)) {
                if (!activation.lifelineId.equals(message.fromId) && !activation.lifelineId.equals(message.toId)) {
                    throw new IllegalArgumentException("The message " + messageId + " doesn't touch the lifeline "
                        + activation.lifelineId + ", but its activation starts or ends there");
                }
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
