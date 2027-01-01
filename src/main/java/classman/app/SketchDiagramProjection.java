package classman.app;

import classman.diagram.common.model.v001.change.StereotypeSlot_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchSourceRewriter_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.StereotypeReference_V001;

/**
 * What a sketch diagram of the model says about the model, taken from it: An icon whose stereotype is named by ID shows the
 * name which the stereotype has now. An icon without an ID which names a stereotype of the profile gets its ID, which
 * is how an icon finds its stereotype again when one is created under its name. An ID which the model doesn't know leaves
 * the icon as it is stored, which is a problem for the sanitizer.
 */
public class SketchDiagramProjection {
  private final ClassmanModel_LIMO model;
  private final SketchStereotypeReferences_V001 references = new SketchStereotypeReferences_V001();
  private final SketchSourceRewriter_V001 rewriter = new SketchSourceRewriter_V001();
  private final DiagramLinkProjection links;

  public SketchDiagramProjection(ClassmanModel_LIMO model) {
    this.model = model;
    this.links = new DiagramLinkProjection(model);
  }

  /** @return the source as the model says it, the stored source itself if the model changes nothing in it or if it can't
   * be read */
  public String project(String storedSource) {
    String withIcons = references.withStereotypes(storedSource, this::showProfileIn);
    return rewriter.rewritten(withIcons, diagram -> links.showModelIn(diagram.links()));
  }

  private void showProfileIn(StereotypeSlot_V001 stereotype) {
    if (stereotype.id() != null) {
      if (model.find(stereotype.id()) instanceof Stereotype_LIMO profileEntry) {
        stereotype.setText(profileEntry.name.get());
      }
      return;
    }
    Stereotype_LIMO named = stereotypeNamed(StereotypeReference_V001.nameOf(stereotype.text()));
    if (named != null) {
      stereotype.setId(named.id());
    }
  }

  private Stereotype_LIMO stereotypeNamed(String name) {
    return model.stereotypes().stream().filter(stereotype -> stereotype.name.get().equals(name)).findFirst().orElse(null);
  }
}
