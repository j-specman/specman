package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.model.v001.AnchorLineModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;

/**
 * Knows which elements go away when the marks of a change set are accepted or rejected: the marked ones, and
 * everything which hangs on them. A class takes its relations along, and an attribute the dependencies which start
 * or end at it, a note takes its anchor lines along, and so does
 * the class, attribute or relation an anchor line leads to. A note goes along with what it is attached to only if that
 * is all it is attached to: a note which hangs on other elements as well stays and loses just the line to what goes.
 * An association class link goes with its class and with its relation, the class
 * itself stays where only the relation goes. An anchor line which a change set removed doesn't attach its note any more, unless
 * it was removed together with the note, by the same change set: then it still counts, so that the note goes with the
 * target which the deletion of the note's lines was a consequence of.
 */
class VanishingElements_V001 {
    private final String changeSet;
    private final ChangeResolution_V001 resolution;
    private final Set<String> classIds = new HashSet<>();
    private final Set<String> memberIds = new HashSet<>();
    private final Set<String> relationIds = new HashSet<>();
    private final Set<NoteModel_V001> notes = Collections.newSetFromMap(new IdentityHashMap<>());
    private final Set<String> noteIds = new HashSet<>();
    private final Set<String> linkIds = new HashSet<>();

    VanishingElements_V001(ClassDiagramModel_V001 model, String changeSet, ChangeResolution_V001 resolution) {
        this.changeSet = changeSet;
        this.resolution = resolution;
        collectClassAndMemberIds(model);
        collectRelationIds(model);
        collectNotes(model);
        collectLinkIds(model);
    }

    /** True if the mark of a class, attribute, relation, note, anchor line or association class link makes it go away. */
    boolean vanishes(ChangeModel_V001 change) {
        return resolution.removesElement(change, changeSet);
    }

    boolean relationVanishes(AbstractRelationModel_V001 relation) {
        return vanishes(relation.change) || endVanishes(relation.fromId) || endVanishes(relation.toId);
    }

    /** An end of a relation is a class, or for a dependency an attribute. */
    private boolean endVanishes(String endId) {
        return classIds.contains(endId) || memberIds.contains(endId);
    }

    boolean noteVanishes(NoteModel_V001 note) {
        return notes.contains(note);
    }

    boolean attachLineVanishes(AttachLineModel_V001 line) {
        return vanishes(line.change) || noteIds.contains(line.startId) || classIds.contains(line.startId)
            || linkIds.contains(line.startId) || leadsToVanishing(line);
    }

    private boolean leadsToVanishing(AttachLineModel_V001 line) {
        String target = line.targetId;
        return classIds.contains(target) || memberIds.contains(target) || relationIds.contains(target);
    }

    private void collectClassAndMemberIds(ClassDiagramModel_V001 model) {
        for (ClassModel_V001 classModel : model.classes()) {
            boolean classVanishes = vanishes(classModel.change);
            if (classVanishes && classModel.id != null) {
                classIds.add(classModel.id);
            }
            collectMemberIds(classModel, classVanishes);
        }
    }

    private void collectMemberIds(ClassModel_V001 classModel, boolean classVanishes) {
        for (AbstractMemberModel_V001 member : classModel.allMembers()) {
            if (member.id != null && (classVanishes || vanishes(member.change))) {
                memberIds.add(member.id);
            }
        }
    }

    private void collectRelationIds(ClassDiagramModel_V001 model) {
        for (AbstractRelationModel_V001 relation : model.relations()) {
            if (relation.id != null && relationVanishes(relation)) {
                relationIds.add(relation.id);
            }
        }
    }

    /** A link goes if its own mark says so. Its anchor lines go with it. */
    private void collectLinkIds(ClassDiagramModel_V001 model) {
        for (LinkModel_V001 link : model.links()) {
            if (link.id != null && vanishes(link.change)) {
                linkIds.add(link.id);
            }
        }
    }

    /** A note goes if its own mark says so, or if it has lines which attach it and all of them lead to something which
     * goes. A note which hangs on something else as well stays, only its line to what goes, goes. */
    private void collectNotes(ClassDiagramModel_V001 model) {
        for (NoteModel_V001 note : model.notes()) {
            if (vanishes(note.change) || attachedToVanishingOnly(model, note)) {
                notes.add(note);
                if (note.id != null) {
                    noteIds.add(note.id);
                }
            }
        }
    }

    private boolean attachedToVanishingOnly(ClassDiagramModel_V001 model, NoteModel_V001 note) {
        List<AnchorLineModel_V001> attaching = model.anchorLines().stream().filter(line -> attaches(line, note)).toList();
        return !attaching.isEmpty() && attaching.stream().allMatch(this::leadsToVanishing);
    }

    /** True if the line starts at the note and no change set removed it, or the change set which removed it removed
     * the note too. */
    private boolean attaches(AnchorLineModel_V001 anchorLine, NoteModel_V001 note) {
        if (note.id == null || !note.id.equals(anchorLine.startId)) {
            return false;
        }
        return !anchorLine.isRemoved() || removedTogether(anchorLine, note);
    }

    private boolean removedTogether(AnchorLineModel_V001 anchorLine, NoteModel_V001 note) {
        return note.isRemoved()
            && note.change.changeSet.equals(anchorLine.change.changeSet);
    }
}
