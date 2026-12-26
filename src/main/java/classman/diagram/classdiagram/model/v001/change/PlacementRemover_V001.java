package classman.diagram.classdiagram.model.v001.change;

import classman.diagram.classdiagram.model.v001.AbstractRelationModel_V001;
import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.common.model.v001.AttachLineModel_V001;
import classman.model.v001.shared.AbstractMemberModel_V001;

import java.util.HashSet;
import java.util.Set;

/**
 * Takes the places of elements of the model out of a class diagram, without any change marks: the classes among them,
 * the relations which end at them or which are among them, and the lines which attach to any of these or which are
 * among them, the association class links and the anchor lines. Notes stay, they belong to the diagram alone; only
 * their anchor lines go. The model is changed in place.
 */
public class PlacementRemover_V001 {

  /** @param ids the IDs of the classes, attributes, methods and relations which are no longer placed. The attributes and
   * methods of a class which goes are not needed, the class takes along what it shows of them itself. */
  public void remove(ClassDiagramModel_V001 diagram, Set<String> ids) {
    Set<String> gone = new HashSet<>(ids);
    removeClasses(diagram, gone);
    removeRelations(diagram, gone);
    diagram.elements.removeIf(element -> element instanceof AttachLineModel_V001 line
      && (line.refersToOneOf(gone) || gone.contains(line.id)));
  }

  private void removeClasses(ClassDiagramModel_V001 diagram, Set<String> gone) {
    for (ClassModel_V001 box : diagram.classes()) {
      if (box.id != null && gone.contains(box.id)) {
        for (AbstractMemberModel_V001 member : box.allMembers()) {
          if (member.id != null) {
            gone.add(member.id);
          }
        }
      }
    }
    diagram.elements.removeIf(element -> element instanceof ClassModel_V001 box && box.id != null
      && gone.contains(box.id));
  }

  private void removeRelations(ClassDiagramModel_V001 diagram, Set<String> gone) {
    for (AbstractRelationModel_V001 relation : diagram.relations()) {
      if (relation.id != null && (gone.contains(relation.id) || gone.contains(relation.fromId)
        || gone.contains(relation.toId))) {
        gone.add(relation.id);
      }
    }
    diagram.elements.removeIf(element -> element instanceof AbstractRelationModel_V001 relation
      && (gone.contains(relation.id) || gone.contains(relation.fromId) || gone.contains(relation.toId)));
  }
}
