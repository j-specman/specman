package classman.model.v001.builder;

import classman.model.v001.shared.RelationType_V001;
import classman.model.v001.RelationModel_V001;

/** Builds a relation between two elements, with a generated ID of its own. The ends are named by the IDs of the
 * elements or by their names, which the model builder looks up: {@code association("Kunde", "Konto").from("1").to("*")}. */
public class RelationBuilder implements ModelElementBuilder {
  private final RelationModel_V001 model;

  private RelationBuilder(RelationType_V001 type, String fromId, String toId) {
    model = new RelationModel_V001(type, fromId, toId);
    model.id = GeneratedIds.next();
  }

  public static RelationBuilder association(String fromId, String toId) {
    return new RelationBuilder(RelationType_V001.ASSOCIATION, fromId, toId);
  }

  public static RelationBuilder implementsRelation(String fromId, String toId) {
    return new RelationBuilder(RelationType_V001.IMPLEMENTS, fromId, toId);
  }

  public static RelationBuilder dependency(String fromId, String toId) {
    return new RelationBuilder(RelationType_V001.DEPENDENCY, fromId, toId);
  }

  /** The relation gets this ID instead of a generated one, for a test which refers to it. */
  public RelationBuilder id(String id) {
    model.id = id;
    return this;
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
