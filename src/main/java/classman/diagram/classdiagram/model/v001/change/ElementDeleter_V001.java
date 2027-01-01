package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.common.model.v001.change.AbstractElementDeleter_V001;
import classman.diagram.common.model.v001.change.ChangeResolution_V001;
import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;
import classman.model.v001.shared.ChangeModel_V001;
import classman.model.v001.shared.ChangeType_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.NoteModel_V001;

import java.util.ArrayList;
import java.util.List;

/**
 * Deletes a class, note, attribute or method from a diagram, together with what hangs on it: the relations of a class
 * and the notes and links attached to it, see {@link VanishingElements_V001}. The model is changed in place.
 * <p>
 * See {@link AbstractElementDeleter_V001} for the rules with and without change tracking. The cascade is the one of
 * accepting the removal of an element.
 */
public class ElementDeleter_V001
    extends AbstractElementDeleter_V001<ClassDiagramModel_V001, AbstractDiagramElementModel_V001> {
    private final ChangeResolver_V001 resolver = new ChangeResolver_V001();

    @Override
    protected void accept(ClassDiagramModel_V001 model, String changeSet) {
        resolver.accept(model, changeSet);
    }

    /** Removes the attribute or method and the notes and dependencies which hang on it. */
    public void delete(ClassDiagramModel_V001 model, AbstractMemberModel_V001 member) {
        member.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        resolver.accept(model, DELETING);
    }

    /** Removes the attribute or method if a change set has added it, with the notes which are attached to it. Otherwise it is
     * marked as removed by the change set, and so are the notes attached to it and their anchor lines, except those
     * which a change set has added: they are removed right away. A member which is removed already stays as it is. */
    public void delete(ClassDiagramModel_V001 model, AbstractMemberModel_V001 member, String changeSet) {
        if (member.change != null && member.change.type == ChangeType_V001.ADDED) {
            delete(model, member);
            return;
        }
        if (member.change != null) {
            return;
        }
        member.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        List<AbstractDiagramElementModel_V001> going = hangingOn(model);
        member.change = new ChangeModel_V001(ChangeType_V001.REMOVED, changeSet);
        markGoing(model, going, changeSet);
    }

    /** The element and what goes with it: found out by the cascade of removing the element. */
    @Override
    protected List<AbstractDiagramElementModel_V001> goingWith(ClassDiagramModel_V001 model,
                                                             AbstractDiagramElementModel_V001 element) {
        ChangeModel_V001 originalChange = element.change;
        element.change = new ChangeModel_V001(ChangeType_V001.REMOVED, DELETING);
        List<AbstractDiagramElementModel_V001> going = new ArrayList<>();
        going.add(element);
        going.addAll(hangingOn(model, element));
        element.change = originalChange;
        return going;
    }

    /** The relations, notes, links, anchor lines and association class links which go if what is marked as removed by
     * {@link #DELETING} goes, but not the marked element itself. */
    private List<AbstractDiagramElementModel_V001> hangingOn(ClassDiagramModel_V001 model,
                                                             AbstractDiagramElementModel_V001 element) {
        VanishingElements_V001 vanishing = new VanishingElements_V001(model, DELETING, ChangeResolution_V001.ACCEPT);
        List<AbstractDiagramElementModel_V001> going = new ArrayList<>();
        for (AbstractRelationModel_V001 relation : model.relations()) {
            if (relation != element && vanishing.relationVanishes(relation)) {
                going.add(relation);
            }
        }
        for (NoteModel_V001 note : model.notes()) {
            if (note != element && vanishing.noteVanishes(note)) {
                going.add(note);
            }
        }
        for (LinkModel_V001 link : model.links()) {
            if (link != element && vanishing.linkVanishes(link)) {
                going.add(link);
            }
        }
        for (AttachLineModel_V001 line : model.attachLines()) {
            if (line != element && vanishing.attachLineVanishes(line)) {
                going.add(line);
            }
        }
        return going;
    }

    private List<AbstractDiagramElementModel_V001> hangingOn(ClassDiagramModel_V001 model) {
        return hangingOn(model, null);
    }
}
