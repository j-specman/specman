package classman.app;

import classman.app.tree.ElementNames;
import classman.model.live.AbstractElement_LIMO;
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
      return AppTexts.deletionQuestion(AppTexts.KIND_RELATION, of(relation));
    }
    return AppTexts.deletionQuestion(AppTexts.KIND_ASSOCIATION_CLASS_LINK, of((AssocLink_LIMO) element));
  }

  /** @return the kind of a node of the tree as a word, like class */
  static String kindOf(AbstractNode_LIMO node) {
    if (node instanceof Classifier_LIMO classifier) {
      return AppTexts.kindOf(classifier.kind());
    }
    return node instanceof Package_LIMO ? AppTexts.KIND_PACKAGE : AppTexts.KIND_DIAGRAM;
  }

  /** @return the kind and the name, like class Customer */
  static String of(AbstractNode_LIMO node) {
    return kindOf(node) + " " + node.name.get();
  }

  /** @return the ends and the type of the relation with its multiplicities, like Customer 1 -- * Order (association) */
  static String of(Relation_LIMO relation) {
    ClassmanModel_LIMO model = relation.model();
    return ElementNames.of(model.find(relation.fromId.get())) + multiplicity(" ", relation.fromMultiplicity.get(), "")
      + " -- " + multiplicity("", relation.toMultiplicity.get(), " ")
      + ElementNames.of(model.find(relation.toId.get())) + " (" + relation.type.get().keyword() + ")";
  }

  /** @return the association class and the ends of its relation */
  static String of(AssocLink_LIMO link) {
    ClassmanModel_LIMO model = link.model();
    String ends = model.find(link.relationId()) instanceof Relation_LIMO relation
      ? ElementNames.of(model.find(relation.fromId.get())) + " -- " + ElementNames.of(model.find(relation.toId.get()))
      : "?";
    return AppMessages.get("element.association.class.of", ElementNames.of(model.find(link.classId())), ends);
  }

  private static String multiplicity(String before, String multiplicity, String after) {
    return multiplicity == null || multiplicity.isBlank() ? "" : before + multiplicity + after;
  }
}
