package classman.model.live;

import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.shared.TextChangeModel_V001;

/**
 * A relation between two elements of the model, which it names by their IDs: an association, aggregation, composition,
 * inheritance, implementation or dependency. It has no look and no route, those belong to the diagrams.
 */
public class Relation_LIMO extends AbstractElement_LIMO {
  /** Association, aggregation and composition may be changed into each other, the other types stay what they are. */
  public final ModelProperty<RelationType_V001> type;
  /** The ID of the source: the one with the diamond or the subclass. */
  public final ModelProperty<String> fromId;
  /** The ID of the target: the one with the arrowhead, or the superclass or interface. */
  public final ModelProperty<String> toId;
  /** Free text as written, like 1..*, null if there is none. Only association, aggregation and composition have one. */
  public final ModelProperty<String> fromMultiplicity;
  public final ModelProperty<String> toMultiplicity;
  /** Null if no change set changed the multiplicity. */
  public final ModelProperty<TextChangeModel_V001> fromMultiplicityChange;
  public final ModelProperty<TextChangeModel_V001> toMultiplicityChange;
  public final ModelProperty<Boolean> fromArrow;
  public final ModelProperty<Boolean> toArrow;
  /** Null if the relation has no label. */
  public final ModelProperty<String> label;
  /** Null if no change set changed the label. */
  public final ModelProperty<TextChangeModel_V001> labelChange;

  Relation_LIMO(ClassmanModel_LIMO model, String id, RelationType_V001 type, String fromId, String toId) {
    super(model, id);
    this.type = new ModelProperty<>(this, "type", type);
    this.fromId = new ModelProperty<>(this, "fromId", fromId);
    this.toId = new ModelProperty<>(this, "toId", toId);
    this.fromMultiplicity = new ModelProperty<>(this, "fromMultiplicity", null);
    this.toMultiplicity = new ModelProperty<>(this, "toMultiplicity", null);
    this.fromMultiplicityChange = new ModelProperty<>(this, "fromMultiplicityChange", null);
    this.toMultiplicityChange = new ModelProperty<>(this, "toMultiplicityChange", null);
    this.fromArrow = new ModelProperty<>(this, "fromArrow", false);
    this.toArrow = new ModelProperty<>(this, "toArrow", false);
    this.label = new ModelProperty<>(this, "label", null);
    this.labelChange = new ModelProperty<>(this, "labelChange", null);
  }

  /** @return the class which the relation starts at: the one at its source, or the one which has the attribute there; null
   * if the source isn't a class or member of the model */
  public Classifier_LIMO sourceClass() {
    return classOf(fromId.get());
  }

  /** @return the class which the relation leads to: the one at its target, or the one which has the attribute there; null
   * if the target isn't a class or member of the model */
  public Classifier_LIMO targetClass() {
    return classOf(toId.get());
  }

  private Classifier_LIMO classOf(String endId) {
    AbstractElement_LIMO end = model().find(endId);
    if (end instanceof AbstractMember_LIMO member) {
      return member.classifier();
    }
    return end instanceof Classifier_LIMO classifier ? classifier : null;
  }
}
