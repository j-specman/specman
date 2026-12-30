package classman.model.live.io;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.v001.AssocLinkModel_V001;
import classman.model.v001.RelationModel_V001;

/**
 * Gives the live model what an editor has made of a relation: one it has created, and the changes of the type, the ends,
 * the multiplicities, the arrowheads and the label of one which exists. It is done through the model, so that it is
 * recorded for undo and told to the listeners, in whatever step the caller has composed. The marks of the texts are
 * taken over, and the mark of a relation which the editor has created. The mark of one which exists stays with the
 * diagram.
 */
public class RelationUpdater {
  private final ClassmanModel_LIMO model;

  public RelationUpdater(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** Creates the relation with the ID and the content of the wanted one.
   * @return the relation, null if its ID is taken or an end of it is no class or member of the model */
  public Relation_LIMO create(RelationModel_V001 wanted) {
    if (wanted.id == null || model.find(wanted.id) != null || !isEnd(wanted.fromId) || !isEnd(wanted.toId)) {
      return null;
    }
    Relation_LIMO created = model.createRelation(wanted.id, wanted.type, wanted.fromId, wanted.toId);
    update(created, wanted);
    created.change.set(wanted.change);
    return created;
  }

  /** Changes what differs from the wanted relation, unless an end of it is no class or member of the model. */
  public void update(Relation_LIMO relation, RelationModel_V001 wanted) {
    if (!isEnd(wanted.fromId) || !isEnd(wanted.toId)) {
      return;
    }
    fillContent(relation, wanted);
  }

  /** Gives the relation the type, the ends and the texts and arrowheads of the wanted one, whether or not its ends exist. */
  static void fillContent(Relation_LIMO relation, RelationModel_V001 wanted) {
    relation.type.set(wanted.type);
    relation.fromId.set(wanted.fromId);
    relation.toId.set(wanted.toId);
    relation.fromMultiplicity.set(wanted.fromMultiplicity);
    relation.toMultiplicity.set(wanted.toMultiplicity);
    relation.fromArrow.set(wanted.fromArrow);
    relation.toArrow.set(wanted.toArrow);
    relation.label.set(wanted.label);
    relation.fromMultiplicityChange.set(wanted.fromMultiplicityChange);
    relation.toMultiplicityChange.set(wanted.toMultiplicityChange);
    relation.labelChange.set(wanted.labelChange);
  }

  /** Makes the class the association class of the relation, if both are in the model and neither has a link yet.
   * @return the link, null if there is none to make or one of them has one */
  public AssocLink_LIMO createLink(AssocLinkModel_V001 wanted) {
    boolean isFree = wanted.id == null || model.find(wanted.id) == null;
    boolean hasEnds = model.find(wanted.classId) instanceof Classifier_LIMO
      && model.find(wanted.relationId) instanceof Relation_LIMO relation && relation.type.get().isAssociationLike();
    if (!isFree || !hasEnds || isLinked(wanted.classId, wanted.relationId)) {
      return null;
    }
    return wanted.id == null ? model.createAssocLink(wanted.classId, wanted.relationId)
      : model.createAssocLink(wanted.id, wanted.classId, wanted.relationId);
  }

  private boolean isLinked(String classId, String relationId) {
    return model.assocLinks().stream()
      .anyMatch(link -> link.classId().equals(classId) || link.relationId().equals(relationId));
  }

  private boolean isEnd(String id) {
    AbstractElement_LIMO element = model.find(id);
    return element instanceof Classifier_LIMO || element instanceof AbstractMember_LIMO;
  }
}
