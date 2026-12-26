package classman.model.v001.builder;

import classman.classdiagram.model.v001.RelationType_V001;
import classman.model.v001.RelationModel_V001;

/** Builds a relation: {@code RelationBuilder.association("e0000001", "04de91aa", "c3d4e5f6").from("1").to("*").arrowToTarget()}. */
public class RelationBuilder implements ModelElementBuilder {
  private final RelationModel_V001 model;

  private RelationBuilder(RelationType_V001 type, String id, String fromId, String toId) {
    model = new RelationModel_V001(type, fromId, toId);
    model.id = id;
  }

  public static RelationBuilder association(String id, String fromId, String toId) {
    return new RelationBuilder(RelationType_V001.ASSOCIATION, id, fromId, toId);
  }

  public static RelationBuilder implementsRelation(String id, String fromId, String toId) {
    return new RelationBuilder(RelationType_V001.IMPLEMENTS, id, fromId, toId);
  }

  public static RelationBuilder dependency(String id, String fromId, String toId) {
    return new RelationBuilder(RelationType_V001.DEPENDENCY, id, fromId, toId);
  }

  /** The multiplicity at the source. */
  public RelationBuilder from(String multiplicity) {
    model.fromMultiplicity = multiplicity;
    return this;
  }

  /** The multiplicity at the target. */
  public RelationBuilder to(String multiplicity) {
    model.toMultiplicity = multiplicity;
    return this;
  }

  public RelationBuilder arrowToTarget() {
    model.toArrow = true;
    return this;
  }

  public RelationBuilder label(String label) {
    model.label = label;
    return this;
  }

  @Override
  public RelationModel_V001 build() {
    return model;
  }
}
