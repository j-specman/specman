package classman.app;

import classman.diagram.classdiagram.model.v001.change.ElementDeleter_V001;
import classman.diagram.classdiagram.model.v001.change.SourceRewriter_V001;
import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.change.AbstractElementDeleter_V001;
import classman.diagram.common.model.v001.change.AbstractSourceRewriter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceElementDeleter_V001;
import classman.diagram.sequencediagram.model.v001.change.SequenceSourceRewriter_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchElementDeleter_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchSourceRewriter_V001;
import classman.model.live.Diagram_LIMO;
import classman.model.v001.shared.AbstractElementModel_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.function.Function;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;

/**
 * What the diagrams which stay need when diagrams go: there are no links to a diagram which isn't there, so the links to
 * it leave the diagrams of every kind, with the lines which hang on them. While changes are tracked they are marked as
 * removed instead, as the diagram itself is, so that the change can be rejected.
 */
class DiagramLinkRemoval {
  private final Set<String> diagramIds;
  private final SourceRewriter_V001 classRewriter = new SourceRewriter_V001();
  private final SequenceSourceRewriter_V001 sequenceRewriter = new SequenceSourceRewriter_V001();
  private final SketchSourceRewriter_V001 sketchRewriter = new SketchSourceRewriter_V001();
  private final ElementDeleter_V001 classDeleter = new ElementDeleter_V001();
  private final SequenceElementDeleter_V001 sequenceDeleter = new SequenceElementDeleter_V001();
  private final SketchElementDeleter_V001 sketchDeleter = new SketchElementDeleter_V001();

  /** @param diagramIds the IDs of the diagrams which go */
  DiagramLinkRemoval(Set<String> diagramIds) {
    this.diagramIds = diagramIds;
  }

  /** @return the names of the links in the diagram which lead to a diagram which goes, in the order of the diagram;
   * none if the source can't be read or the kind of the diagram has no links */
  List<String> linksIn(Diagram_LIMO diagram) {
    List<LinkModel_V001> links = switch (diagram.kind()) {
      case CLASS_KIND -> linksOf(classRewriter, diagram, model -> model.links());
      case SEQUENCE_KIND -> linksOf(sequenceRewriter, diagram, model -> model.links());
      case SKETCH_KIND -> linksOf(sketchRewriter, diagram, model -> model.links());
      default -> List.of();
    };
    return links.stream().map(LinkModel_V001::displayName).toList();
  }

  /** @return the source without the links to the diagrams which go and what hangs on them, the source itself if there
   * is none */
  String withoutLinksIn(Diagram_LIMO diagram) {
    return rewritten(diagram, null);
  }

  /** @return the source with the links to the diagrams which go marked as removed by the change set, and what hangs on
   * them; what a change set has added is removed right away. The source itself if there is no such link. */
  String markedRemovedIn(Diagram_LIMO diagram, String changeSet) {
    return rewritten(diagram, changeSet);
  }

  /** @param changeSet null to remove for good */
  private String rewritten(Diagram_LIMO diagram, String changeSet) {
    String source = diagram.source.get();
    return switch (diagram.kind()) {
      case CLASS_KIND -> rewritten(source, classRewriter, model -> model.links(), classDeleter, changeSet);
      case SEQUENCE_KIND -> rewritten(source, sequenceRewriter, model -> model.links(), sequenceDeleter, changeSet);
      case SKETCH_KIND -> rewritten(source, sketchRewriter, model -> model.links(), sketchDeleter, changeSet);
      default -> source;
    };
  }

  private <M> List<LinkModel_V001> linksOf(AbstractSourceRewriter_V001<M> rewriter, Diagram_LIMO diagram,
                                           Function<M, List<LinkModel_V001>> linksOf) {
    M model = rewriter.read(diagram.source.get());
    return model == null ? List.of() : linksToDeletedDiagrams(linksOf.apply(model));
  }

  @SuppressWarnings("unchecked")
  private <M, E extends AbstractElementModel_V001> String rewritten(
      String source, AbstractSourceRewriter_V001<M> rewriter, Function<M, List<LinkModel_V001>> linksOf,
      AbstractElementDeleter_V001<M, E> deleter, String changeSet) {
    return rewriter.rewritten(source, model -> {
      for (LinkModel_V001 link : linksToDeletedDiagrams(linksOf.apply(model))) {
        if (changeSet == null) {
          deleter.delete(model, (E) link);
        }
        else if (!link.isRemoved()) {
          deleter.delete(model, (E) link, changeSet);
        }
      }
    });
  }

  private List<LinkModel_V001> linksToDeletedDiagrams(List<LinkModel_V001> links) {
    List<LinkModel_V001> leading = new ArrayList<>();
    for (LinkModel_V001 link : links) {
      String targetId = link.targetDiagramId();
      if (targetId != null && diagramIds.contains(targetId)) {
        leading.add(link);
      }
    }
    return leading;
  }
}
