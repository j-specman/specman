package classman.diagram.sequencediagram.render;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.render.AttachTarget;
import classman.diagram.common.render.LinkArea;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.shape.ShapeLayout;
import classman.diagram.sequencediagram.model.v001.ActivationModel_V001;
import classman.diagram.sequencediagram.model.v001.DestroyModel_V001;
import classman.diagram.sequencediagram.model.v001.EventModel_V001;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;
import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceNoteModel_V001;

import java.awt.geom.Point2D;
import java.awt.geom.Rectangle2D;
import java.util.ArrayList;
import java.util.Collection;
import java.util.List;

/** A laid out sequence diagram: the scene, and where its lifelines are, for whoever has to find them with the mouse. */
public class SequenceDiagramLayout {
    public final Scene scene;
    /** The lifelines in the order of the source, which is the order they are drawn. */
    public final List<LifelineArea> lifelineAreas;
    /** The messages in the order of the source, which is the order in time. */
    public final List<MessageArea> messageAreas;
    /** The notes in the order of the source, which is the order they are drawn, the last one on top. */
    public final List<NoteArea> noteAreas;
    /** The links in the order of the source, which is the order they are drawn. */
    public final List<LinkArea> linkAreas;
    /** The anchor lines in the order of the source. */
    public final List<AnchorLineArea> anchorLineAreas;
    /** The destroys in the order of the source. */
    public final List<DestroyArea> destroyAreas;
    /** The activations in the order of the source. */
    public final List<ActivationArea> activationAreas;
    /** The fragments in the order of the source, an outer one before the ones inside of it. */
    public final List<FragmentArea> fragmentAreas;
    /** The free boxes, the colored areas below all parts, in the order they are drawn, the last one on top. */
    public final List<ShapeLayout> freeBoxes;

    public SequenceDiagramLayout(Scene scene, List<LifelineArea> lifelineAreas, List<MessageArea> messageAreas,
                                 List<NoteArea> noteAreas, List<LinkArea> linkAreas, List<AnchorLineArea> anchorLineAreas,
                                 List<DestroyArea> destroyAreas, List<ActivationArea> activationAreas,
                                 List<FragmentArea> fragmentAreas, List<ShapeLayout> freeBoxes) {
        this.scene = scene;
        this.lifelineAreas = List.copyOf(lifelineAreas);
        this.messageAreas = List.copyOf(messageAreas);
        this.noteAreas = List.copyOf(noteAreas);
        this.linkAreas = List.copyOf(linkAreas);
        this.anchorLineAreas = List.copyOf(anchorLineAreas);
        this.destroyAreas = List.copyOf(destroyAreas);
        this.activationAreas = List.copyOf(activationAreas);
        this.fragmentAreas = List.copyOf(fragmentAreas);
        this.freeBoxes = List.copyOf(freeBoxes);
    }

    /** @return where the free box is drawn, null if it is not a free box of this layout */
    public ShapeLayout freeBoxOf(AbstractDiagramElementModel_V001 box) {
        for (ShapeLayout candidate : freeBoxes) {
            if (candidate.shape == box) {
                return candidate;
            }
        }
        return null;
    }

    /** @return where the fragment is, null if it is not a fragment of this layout */
    public FragmentArea areaOf(FragmentModel_V001 fragment) {
        for (FragmentArea area : fragmentAreas) {
            if (area.fragment == fragment) {
                return area;
            }
        }
        return null;
    }

    /** @return where the activation is, null if it is not an activation of this layout */
    public ActivationArea areaOf(ActivationModel_V001 activation) {
        for (ActivationArea area : activationAreas) {
            if (area.activation == activation) {
                return area;
            }
        }
        return null;
    }

    /** @return the activation whose bar the point is on, the innermost one if bars lie on each other, null if there is
     * none */
    public ActivationArea activationAreaAt(Point2D point) {
        ActivationArea hit = null;
        for (ActivationArea area : activationAreas) {
            if (area.contains(point) && (hit == null || area.level >= hit.level)) {
                hit = area;
            }
        }
        return hit;
    }

    /** @return the messages whose arrow starts or ends at the bar, in the order of the time: where it meets the bar, as
     * the layout lets it. The end of a create or a delete at the middle of a lifeline is at no bar. */
    public List<MessageModel_V001> messagesAtBar(ActivationArea bar) {
        List<MessageModel_V001> messages = new ArrayList<>();
        for (MessageArea area : messageAreas) {
            MessageModel_V001 message = area.message;
            if (meets(area, true, bar) || !message.kind.endsAtMiddleOfLifeline() && meets(area, false, bar)) {
                messages.add(message);
            }
        }
        return messages;
    }

    private boolean meets(MessageArea area, boolean atStart, ActivationArea bar) {
        MessageModel_V001 message = area.message;
        return (atStart ? message.fromId : message.toId) != null
            && ActivationLayouter.barAt(activationAreas, message, atStart, area.yOf(atStart)) == bar;
    }

    /** @return the activation which the start or the end of the arrow of the message hangs at, as the layout decides it:
     * the one which the message names, else the one which it starts or ends, else the innermost one of the lifeline at
     * the y of the arrow. Null if there is none, or if the message is not a message of this layout. */
    public ActivationArea activationOf(MessageModel_V001 message, boolean atStart) {
        MessageArea area = areaOf(message);
        return area == null ? null : ActivationLayouter.barAt(activationAreas, message, atStart, area.yOf(atStart));
    }

    /** @return the bar which the departure of the synchronous self message leaves that starts the nested bar, null if the
     * bar was not started by a self message */
    public ActivationArea outerBarOf(ActivationArea nested) {
        for (MessageArea area : messageAreas) {
            MessageModel_V001 message = area.message;
            boolean isStarter = message.id != null && message.id.equals(nested.activation.fromId);
            if (isStarter && message.isSelf() && message.kind == MessageKind_V001.MESSAGE) {
                ActivationArea outer = activationOf(message, true);
                return outer == nested ? null : outer;
            }
        }
        return null;
    }

    /** @return true if a bar of an activation of the lifeline is there at the y, edges included */
    public boolean hasBarAt(String lifelineId, double y) {
        return barAt(lifelineId, y) != null;
    }

    /** @return the innermost bar of the lifeline which is there at the y, edges included, null if there is none */
    public ActivationArea barAt(String lifelineId, double y) {
        ActivationArea innermost = null;
        for (ActivationArea area : activationAreas) {
            boolean isThere = area.activation.lifelineId.equals(lifelineId) && y >= area.bar.y && y <= area.bar.getMaxY();
            if (isThere && (innermost == null || area.level > innermost.level)) {
                innermost = area;
            }
        }
        return innermost;
    }

    /** @return where the destroy is, null if it is not a destroy of this layout */
    public DestroyArea areaOf(DestroyModel_V001 destroy) {
        for (DestroyArea area : destroyAreas) {
            if (area.destroy == destroy) {
                return area;
            }
        }
        return null;
    }

    /** @return the destroy whose X is at most the tolerance away from the point, the latest one if there are several,
     * null if there is none */
    public DestroyArea destroyAreaAt(Point2D point, double tolerance) {
        for (int i = destroyAreas.size() - 1; i >= 0; i--) {
            if (destroyAreas.get(i).contains(point, tolerance)) {
                return destroyAreas.get(i);
            }
        }
        return null;
    }

    /** @return the y of the row of the event: the arrow of a message (the one which leaves, for a self message), the middle
     * of the X of a destroy, the top of the box of a fragment
     * @throws IllegalArgumentException if the event is no row of this layout */
    public double rowYOf(EventModel_V001 event) {
        if (event instanceof FragmentModel_V001 fragment && areaOf(fragment) != null) {
            return areaOf(fragment).box.y;
        }
        if (event instanceof DestroyModel_V001 destroy && areaOf(destroy) != null) {
            return areaOf(destroy).y;
        }
        if (event instanceof MessageModel_V001 message && areaOf(message) != null) {
            return areaOf(message).arrowY;
        }
        throw new IllegalArgumentException("The event is no row of this layout");
    }

    /** @return what the row of the event takes up: the frame of a message with its text, the square of the X of a destroy,
     * the box of a fragment
     * @throws IllegalArgumentException if the event is no row of this layout */
    public Rectangle2D rowFrameOf(EventModel_V001 event) {
        rowYOf(event);
        if (event instanceof FragmentModel_V001 fragment) {
            return areaOf(fragment).box;
        }
        if (event instanceof DestroyModel_V001 destroy) {
            return areaOf(destroy).frame();
        }
        return areaOf((MessageModel_V001) event).frame();
    }

    /** @return where the lifeline is, null if it is not a lifeline of this layout */
    public LifelineArea areaOf(LifelineModel_V001 lifeline) {
        for (LifelineArea area : lifelineAreas) {
            if (area.lifeline == lifeline) {
                return area;
            }
        }
        return null;
    }

    /** @return true if the head of the lifeline is closer to the head of another lifeline of this layout than
     * {@link SequenceDiagramStyle#MIN_HEAD_DISTANCE}, which also holds for heads which overlap. Heads which are just that far
     * apart are fine. */
    public boolean isTooCloseToAnother(LifelineModel_V001 lifeline) {
        return isTooCloseToAnother(lifeline, List.of());
    }

    /** @param movingAlong lifelines which are moved together with it: their heads are no obstacle
     * @return true if the head of the lifeline is closer to the head of another lifeline than allowed, or over it */
    public boolean isTooCloseToAnother(LifelineModel_V001 lifeline, Collection<LifelineModel_V001> movingAlong) {
        Rectangle2D.Double head = areaOf(lifeline).head;
        double room = SequenceDiagramStyle.MIN_HEAD_DISTANCE;
        Rectangle2D.Double withRoom = new Rectangle2D.Double(head.x - room, head.y - room, head.width + 2 * room,
            head.height + 2 * room);
        for (LifelineArea other : lifelineAreas) {
            if (other.lifeline != lifeline && !movingAlong.contains(other.lifeline) && other.head.intersects(withRoom)) {
                return true;
            }
        }
        return false;
    }

    /** @return where the message is, null if it is not a message of this layout */
    public MessageArea areaOf(MessageModel_V001 message) {
        for (MessageArea area : messageAreas) {
            if (area.message == message) {
                return area;
            }
        }
        return null;
    }

    /** @return the message whose text is at the point, or whose arrow is at most the tolerance away from it, the latest
     * one if there are several, null if there is none */
    public MessageArea messageAreaAt(Point2D point, double tolerance) {
        for (int i = messageAreas.size() - 1; i >= 0; i--) {
            if (messageAreas.get(i).contains(point, tolerance)) {
                return messageAreas.get(i);
            }
        }
        return null;
    }

    /** @return where the link is, null if it is not a link of this layout */
    public LinkArea areaOf(LinkModel_V001 link) {
        for (LinkArea area : linkAreas) {
            if (area.link == link) {
                return area;
            }
        }
        return null;
    }

    /** @return the link whose frame the point is in, the one drawn on top if there are several, null if there is none */
    public LinkArea linkAreaAt(Point2D point) {
        for (int i = linkAreas.size() - 1; i >= 0; i--) {
            if (linkAreas.get(i).frame.contains(point)) {
                return linkAreas.get(i);
            }
        }
        return null;
    }

    /** @return where the note is, null if it is not a note of this layout */
    public NoteArea areaOf(SequenceNoteModel_V001 note) {
        for (NoteArea area : noteAreas) {
            if (area.note == note) {
                return area;
            }
        }
        return null;
    }

    /** @return the note whose box is at the point or at most the tolerance away from it, the one drawn on top if there
     * are several, null if there is none */
    public NoteArea noteAreaAt(Point2D point, double tolerance) {
        for (int i = noteAreas.size() - 1; i >= 0; i--) {
            if (noteAreas.get(i).contains(point, tolerance)) {
                return noteAreas.get(i);
            }
        }
        return null;
    }

    /** @return where the lifeline with the ID is, null if there is none */
    public LifelineArea lifelineAreaWithId(String id) {
        for (LifelineArea area : lifelineAreas) {
            if (id.equals(area.lifeline.id)) {
                return area;
            }
        }
        return null;
    }

    /** @return what an anchor line to the lifeline, message, activation or fragment with the ID leads to, null if there
     * is none */
    public AttachTarget attachTargetWithId(String id) {
        return AttachTargets.find(id, lifelineAreas, messageAreas, activationAreas, fragmentAreas);
    }

    /** @return the frame of the lifeline (its head), message, activation (its bar) or fragment with the ID, null if
     * there is none */
    public Rectangle2D attachFrameWithId(String id) {
        LifelineArea lifeline = lifelineAreaWithId(id);
        if (lifeline != null) {
            return lifeline.head;
        }
        for (MessageArea message : messageAreas) {
            if (id.equals(message.message.id)) {
                return message.frame();
            }
        }
        for (ActivationArea activation : activationAreas) {
            if (id.equals(activation.activation.id)) {
                return activation.bar;
            }
        }
        for (FragmentArea fragment : fragmentAreas) {
            if (id.equals(fragment.fragment.id)) {
                return fragment.box;
            }
        }
        return null;
    }

    /** @return where the anchor line is, null if it is not an anchor line of this layout */
    public AnchorLineArea areaOf(AnchorLineModel_V001 anchorLine) {
        for (AnchorLineArea area : anchorLineAreas) {
            if (area.anchorLine == anchorLine) {
                return area;
            }
        }
        return null;
    }

    /** @return the anchor line which is at most the tolerance away from the point, the latest one if there are
     * several, null if there is none */
    public AnchorLineArea anchorLineAreaAt(Point2D point, double tolerance) {
        for (int i = anchorLineAreas.size() - 1; i >= 0; i--) {
            if (anchorLineAreas.get(i).contains(point, tolerance)) {
                return anchorLineAreas.get(i);
            }
        }
        return null;
    }

    /** @return the lifeline whose head contains the point, or whose line is at most the tolerance away from it, the one
     * drawn on top if there are several, null if there is none */
    public LifelineArea areaAt(Point2D point, double tolerance) {
        for (int i = lifelineAreas.size() - 1; i >= 0; i--) {
            if (lifelineAreas.get(i).contains(point, tolerance)) {
                return lifelineAreas.get(i);
            }
        }
        return null;
    }
}
