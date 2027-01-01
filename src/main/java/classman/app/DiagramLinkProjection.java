package classman.app;

import classman.diagram.common.model.v001.LinkModel_V001;
import classman.diagram.common.model.v001.LocalDiagramUrl_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;

import java.util.List;

/**
 * What the links of a diagram say about the model, taken from it: A link to a diagram of the model shows the name which
 * the diagram has now and has the kind of the diagram as its stereotype, which tells whoever draws the link, without the
 * model, what icon it gets. A link to a diagram which the model doesn't have stays as it is stored, which is a problem
 * for the sanitizer. A link to anything else is not the model's business.
 */
final class DiagramLinkProjection {
  private final ClassmanModel_LIMO model;

  DiagramLinkProjection(ClassmanModel_LIMO model) {
    this.model = model;
  }

  void showModelIn(List<LinkModel_V001> links) {
    links.forEach(this::showModelIn);
  }

  private void showModelIn(LinkModel_V001 link) {
    String targetId = link.targetDiagramId();
    Diagram_LIMO target = targetId == null ? null : model.find(targetId, Diagram_LIMO.class);
    if (target != null) {
      link.url = new LocalDiagramUrl_V001(targetId, target.name.get()).url();
      link.stereotype = target.kind();
    }
  }
}
