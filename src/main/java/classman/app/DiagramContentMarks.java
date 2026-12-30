package classman.app;

import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import common.changes.ChangeSetPalette;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/** Tells which change sets have marks in the source of a diagram. A diagram is read only when its source has changed
 * since it was asked about last time, and only if it has the words of a mark at all. */
final class DiagramContentMarks implements Function<Diagram_LIMO, List<String>> {
  private final DiagramKinds kinds;
  private final Map<String, String> sourcesById = new HashMap<>();
  private final Map<String, List<String>> changeSetsById = new HashMap<>();

  DiagramContentMarks(ClassmanModel_LIMO model) {
    this.kinds = StandaloneClassmanServices.kindsOf(model);
  }

  @Override
  public List<String> apply(Diagram_LIMO diagram) {
    String source = diagram.source.get();
    if (!source.equals(sourcesById.get(diagram.id()))) {
      sourcesById.put(diagram.id(), source);
      changeSetsById.put(diagram.id(), changeSetsWithMarksIn(source));
    }
    return changeSetsById.get(diagram.id());
  }

  private List<String> changeSetsWithMarksIn(String source) {
    List<String> changeSets = new ArrayList<>();
    if (!source.contains("change(") && !source.contains("was(")) {
      return changeSets;
    }
    for (String changeSet : ChangeSetPalette.names()) {
      if (!kinds.accepted(source, changeSet).equals(source)) {
        changeSets.add(changeSet);
      }
    }
    return changeSets;
  }
}
