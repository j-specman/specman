package classman.app;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.AbstractNode_LIMO;
import classman.model.live.AssocLink_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;

/** Words for elements of the model in what the user is told. */
final class ElementDescriptions {
  private ElementDescriptions() {
  }

  /** @return the question whether to delete the element, like Delete class "Customer"? */
  static String question(AbstractElement_LIMO element) {
    if (element instanceof AbstractNode_LIMO node) {
      return AppTexts.deletionQuestion(kindOf(node), node.name.get());
    }
    if (element instanceof Relation_LIMO relation) {
      return AppTexts.deletionQuestion("relation", of(relation));
    }
    return AppTexts.deletionQuestion("association class link", of((AssocLink_LIMO) element));
  }

  /** @return the kind of a node of the tree as a word, like class */
  static String kindOf(AbstractNode_LIMO node) {
    if (node instanceof Classifier_LIMO classifier) {
      return classifier.kind().name().toLowerCase();
    }
    return node instanceof Package_LIMO ? "package" : "diagram";
  }

  /** @return the kind and the name, like class Customer */
  static String of(AbstractNode_LIMO node) {
    return kindOf(node) + " " + node.name.get();
  }

  /** @return the ends and the type of the relation with its multiplicities, like Customer 1 -- * Order (association) */
  static String of(Relation_LIMO relation) {
    ClassmanModel_LIMO model = relation.model();
    return nameOf(model.find(relation.fromId.get())) + multiplicity(" ", relation.fromMultiplicity.get(), "")
      + " -- " + multiplicity("", relation.toMultiplicity.get(), " ")
      + nameOf(model.find(relation.toId.get())) + " (" + relation.type.get().name().toLowerCase() + ")";
  }

  /** @return the association class and the ends of its relation */
  static String of(AssocLink_LIMO link) {
    ClassmanModel_LIMO model = link.model();
    String ends = model.find(link.relationId()) instanceof Relation_LIMO relation
      ? nameOf(model.find(relation.fromId.get())) + " -- " + nameOf(model.find(relation.toId.get()))
      : "?";
    return nameOf(model.find(link.classId())) + " is the association class of " + ends;
  }

  private static String multiplicity(String before, String multiplicity, String after) {
    return multiplicity == null || multiplicity.isBlank() ? "" : before + multiplicity + after;
  }

  private static String nameOf(AbstractElement_LIMO element) {
    if (element instanceof AbstractNode_LIMO node) {
      return node.name.get();
    }
    if (element instanceof AbstractMember_LIMO member) {
      return member.classifier().name.get() + "." + member.name.get();
    }
    return "?";
  }
}
