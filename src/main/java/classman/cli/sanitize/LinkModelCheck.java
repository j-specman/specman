package classman.cli.sanitize;

import classman.diagram.common.model.v001.BuiltInStereotypes_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What the links of a diagram say about the model, checked against the model, for the three kinds of diagram: A link to
 * a diagram has to lead to a diagram of the model, it takes its name from that diagram and has no name of its own, and the
 * stereotypes which name a kind of diagram are for those links only. A link which leads to a diagram which isn't there
 * can't be repaired, because nobody can tell what was meant: it is a problem. A link to anything else is not the model's
 * business.
 * <p>
 * What the model says about a link, the diagram takes from it, see the projections. This class tells what that changes.
 */
final class LinkModelCheck {
  private final ClassmanModel_LIMO model;

  LinkModelCheck(ClassmanModel_LIMO model) {
    this.model = model;
  }

  /** @return what is wrong with the links, one problem in each entry */
  List<String> problemsOf(List<LinkModel_V001> links) {
    List<String> problems = new ArrayList<>();
    for (LinkModel_V001 link : links) {
      String problem = problemOf(link);
      if (problem != null) {
        problems.add(addressOf(link) + ": " + problem);
      }
    }
    return problems;
  }

  private String problemOf(LinkModel_V001 link) {
    String targetId = link.targetDiagramId();
    if (targetId == null) {
      return link.stereotype != null && BuiltInStereotypes_V001.isBuiltIn(link.stereotype)
        ? "<<" + link.stereotype + ">> is for links to diagrams" : null;
    }
    String problem = ModelReferences.problemOf(model, targetId, Diagram_LIMO.class, "a diagram");
    if (problem == null && link.name != null) {
      return "a link to a diagram takes its name from the diagram, not from a name of its own";
    }
    return problem;
  }

  /** @return what the model changes in the links when the file is written: the lists hold the same links, before and
   * after the projection. One entry for each difference. */
  List<String> changesOf(List<LinkModel_V001> before, List<LinkModel_V001> after) {
    List<String> changes = new ArrayList<>();
    for (int i = 0; i < Math.min(before.size(), after.size()); i++) {
      addChangesOfLink(before.get(i), after.get(i), changes);
    }
    return changes;
  }

  private static void addChangesOfLink(LinkModel_V001 old, LinkModel_V001 now, List<String> changes) {
    String address = addressOf(now);
    if (!Objects.equals(old.displayName(), now.displayName())) {
      changes.add(address + ": name \"" + old.displayName() + "\" -> \"" + now.displayName() + "\"");
    }
    if (!Objects.equals(old.stereotype, now.stereotype)) {
      changes.add(address + ": stereotype " + textOf(old.stereotype) + " -> " + textOf(now.stereotype));
    }
  }

  private static String textOf(String stereotype) {
    return stereotype == null ? "none" : "<<" + stereotype + ">>";
  }

  private static String addressOf(LinkModel_V001 link) {
    return link.id == null ? "link at(" + link.x + ", " + link.y + ")" : "link (" + link.id + ")";
  }
}
