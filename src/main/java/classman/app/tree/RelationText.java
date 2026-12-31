package classman.app.tree;

import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Relation_LIMO;

/** How a relation is written in the tree below the class it starts at, like in the diagram source: its type, the member
 * it starts at if it starts at one, the multiplicities around an arrow, the class it leads to, and its label. */
public final class RelationText {
  private RelationText() {
  }

  /** @return text like association 1 -> * Order "owns", or dependency total -> Customer */
  public static String of(Relation_LIMO relation) {
    StringBuilder text = new StringBuilder(relation.type.get().keyword()).append(' ');
    if (relation.model().find(relation.fromId.get()) instanceof AbstractMember_LIMO member) {
      text.append(member.name.get()).append(' ');
    }
    appendMultiplicity(text, relation.fromMultiplicity.get());
    text.append("-> ");
    appendMultiplicity(text, relation.toMultiplicity.get());
    text.append(ElementNames.of(relation.model().find(relation.toId.get())));
    if (relation.label.get() != null && !relation.label.get().isBlank()) {
      text.append(" \"").append(relation.label.get()).append('"');
    }
    return text.toString();
  }

  private static void appendMultiplicity(StringBuilder text, String multiplicity) {
    if (multiplicity != null && !multiplicity.isBlank()) {
      text.append(multiplicity).append(' ');
    }
  }
}
