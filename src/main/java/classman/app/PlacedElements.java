package classman.app;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;

import java.util.HashSet;
import java.util.Set;

/** What a class diagram source places: the IDs of its classes, relations and association class links. */
final class PlacedElements {
  private static final SourceRewriter_V001 READER = new SourceRewriter_V001();

  private PlacedElements() {
  }

  /** @return the IDs, empty if the source can't be read */
  static Set<String> idsIn(String source) {
    Set<String> ids = new HashSet<>();
    ClassDiagramModel_V001 diagram = READER.read(source);
    if (diagram == null) {
      return ids;
    }
    diagram.classes().forEach(box -> ids.add(box.id));
    diagram.relations().forEach(relation -> ids.add(relation.id));
    diagram.assocClassLinks().forEach(link -> ids.add(link.id));
    ids.remove(null);
    return ids;
  }
}
