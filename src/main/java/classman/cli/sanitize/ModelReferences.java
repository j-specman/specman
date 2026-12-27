package classman.cli.sanitize;

import classman.model.live.AbstractElement_LIMO;
import classman.model.live.AbstractMember_LIMO;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Package_LIMO;
import classman.model.live.Relation_LIMO;
import classman.model.live.Stereotype_LIMO;

/** How a diagram names an element of the model, by ID, and what is said when the ID names something else than it should. */
final class ModelReferences {
  private ModelReferences() {
  }

  /** @param expected the kind of element which the ID has to name
   * @param noun the element as the message says it, like "a class"
   * @return what is wrong with the ID, null if the model has an element of the kind with it */
  static String problemOf(ClassmanModel_LIMO model, String id, Class<? extends AbstractElement_LIMO> expected, String noun) {
    AbstractElement_LIMO element = model.find(id);
    if (element == null) {
      return "the model has nothing with this ID";
    }
    return expected.isInstance(element) ? null : "the ID belongs to " + describe(element) + " of the model, not to " + noun;
  }

  static String describe(AbstractElement_LIMO element) {
    if (element instanceof Classifier_LIMO classifier) {
      String keyword = classifier.kind().keyword;
      return ("aeiou".indexOf(keyword.charAt(0)) >= 0 ? "an " : "a ") + keyword;
    }
    if (element instanceof Package_LIMO) {
      return "a package";
    }
    if (element instanceof Diagram_LIMO) {
      return "a diagram";
    }
    if (element instanceof Relation_LIMO) {
      return "a relation";
    }
    if (element instanceof AbstractMember_LIMO) {
      return "a member";
    }
    return element instanceof Stereotype_LIMO ? "a stereotype" : "an element";
  }
}
