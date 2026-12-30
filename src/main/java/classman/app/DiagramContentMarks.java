package classman.app;

import classman.diagram.kind.DiagramKinds;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.v001.shared.io.SourceText_V001;
import common.changes.ChangeSetPalette;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Tells which change sets have marks in the source of a diagram, so that the model tree can show that a diagram has
 * changes without being asked to open it.
 * <p>
 * Reading a source is the expensive part, so it is avoided where it can be. First a quick look at the text: a source
 * without the start of a mark, change( or was(, has none, and that is the case for nearly every diagram, so most are
 * never read at all (see {@link SourceText_V001#mayHaveChangeMarks}). Only a source which passes is read, once for each
 * change set of the palette: accepting the change set changes the source if and only if it has a mark of that set. The
 * answer is remembered for each diagram as long as its source stays the same.
 * <p>
 * A mark of a change set which the palette doesn't have is not found.
 */
final class DiagramContentMarks implements Function<Diagram_LIMO, List<String>> {
  private final DiagramKinds kinds;
  private final Map<String, String> sourcesById = new HashMap<>();
  private final Map<String, List<String>> changeSetsById = new HashMap<>();

  DiagramContentMarks(ClassmanModel_LIMO model) {
    this.kinds = StandaloneClassmanServices.kindsOf(model);
  }

  /** @return the names of the change sets which have marks in the source of the diagram, none for a diagram without */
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
    if (!SourceText_V001.mayHaveChangeMarks(source)) {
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
