package classman.app;

import classman.diagram.sequencediagram.model.v001.LifelineModel_V001;
import classman.diagram.sequencediagram.model.v001.SequenceDiagramModel_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

/**
 * What a sequence diagram needs when classes go: a lifeline whose type is such a class loses its type, so that no
 * reference to a class which doesn't exist is left, and no text of a type which isn't there any more.
 */
class LifelineTypeRemoval {
  private final Set<String> classIds;
  private final SequenceSourceRewriter_V001 rewriter = new SequenceSourceRewriter_V001();

  /** @param classIds the IDs of the classes which go */
  LifelineTypeRemoval(Set<String> classIds) {
    this.classIds = classIds;
  }

  /** @return the names of the lifelines of the diagram whose type is one of the classes, in the order of the diagram,
   * none if the source can't be read */
  List<String> lifelinesIn(String source) {
    List<String> names = new ArrayList<>();
    SequenceDiagramModel_V001 diagram = rewriter.read(source);
    if (diagram != null) {
      diagram.lifelines().stream().filter(this::hasTypeWhichGoes).forEach(lifeline -> names.add(lifeline.name));
    }
    return names;
  }

  /** @return the source without the types of those lifelines, the source itself if there is none */
  String withoutTypesIn(String source) {
    if (lifelinesIn(source).isEmpty()) {
      return source;
    }
    return rewriter.rewritten(source, diagram -> diagram.lifelines().stream().filter(this::hasTypeWhichGoes)
      .forEach(LifelineTypeRemoval::removeType));
  }

  private boolean hasTypeWhichGoes(LifelineModel_V001 lifeline) {
    return lifeline.typeId != null && classIds.contains(lifeline.typeId);
  }

  private static void removeType(LifelineModel_V001 lifeline) {
    lifeline.type = null;
    lifeline.typeChange = null;
    lifeline.typeId = null;
  }
}
