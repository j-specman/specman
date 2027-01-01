package classman.cli.sanitize;

import classman.app.SketchDiagramProjection;
import classman.diagram.common.model.v001.change.StereotypeBearer_V001;
import classman.diagram.sketchdiagram.model.v001.SketchDiagramModel_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchSourceRewriter_V001;
import classman.diagram.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Stereotype_LIMO;
import classman.model.v001.shared.StereotypeReference_V001;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;

/**
 * What a sketch diagram says about the model, checked against the model: The icon may name a stereotype of the profile by
 * ID. An ID which the model doesn't know, or which belongs to another kind of element, can't be repaired, because nobody
 * can tell what was meant: it is a problem. A name without an ID is allowed, the icon shows the problem icon then. Which
 * metaclass the stereotype applies to doesn't matter, an icon is only a picture.
 * <p>
 * What the model says about the icons, the diagram takes from it, see {@link SketchDiagramProjection}. This class tells what
 * that changes in a diagram, one entry for each icon whose name or ID differs.
 */
public final class SketchDiagramModelCheck {
  private final ClassmanModel_LIMO model;
  private final SketchDiagramProjection projection;
  private final SketchStereotypeReferences_V001 references = new SketchStereotypeReferences_V001();
  private final SketchSourceRewriter_V001 rewriter = new SketchSourceRewriter_V001();
  private final LinkModelCheck links;

  public SketchDiagramModelCheck(ClassmanModel_LIMO model) {
    this.model = model;
    this.projection = new SketchDiagramProjection(model);
    this.links = new LinkModelCheck(model);
  }

  /** @return what is wrong with the icons and links of the diagram, one problem in each entry, none if the source can't
   * be read: that is reported where it is read */
  public List<String> problemsOf(String source) {
    List<String> problems = new ArrayList<>();
    for (StereotypeBearer_V001 icon : references.bearersOf(source)) {
      if (icon.stereotype.id() == null) {
        continue;
      }
      String problem = ModelReferences.problemOf(model, icon.stereotype.id(), Stereotype_LIMO.class, "a stereotype");
      if (problem != null) {
        problems.add(addressOf(icon) + ": stereotype \"" + nameOf(icon) + "\": " + problem);
      }
    }
    SketchDiagramModel_V001 diagram = rewriter.read(source);
    if (diagram != null) {
      problems.addAll(links.problemsOf(diagram.links()));
    }
    return problems;
  }

  /** @return what the model changes in the diagram when the file is written, one entry for each difference, none if
   * it changes nothing or the source can't be read */
  public List<String> changesOf(String storedSource) {
    List<StereotypeBearer_V001> before = references.bearersOf(storedSource);
    String projected = projection.project(storedSource);
    List<StereotypeBearer_V001> after = references.bearersOf(projected);
    List<String> changes = new ArrayList<>();
    for (int i = 0; i < Math.min(before.size(), after.size()); i++) {
      if (!Objects.equals(nameOf(before.get(i)), nameOf(after.get(i)))) {
        changes.add(addressOf(after.get(i)) + ": stereotype \"" + nameOf(before.get(i)) + "\" -> \"" + nameOf(after.get(i)) + "\"");
      }
      if (before.get(i).stereotype.id() == null && after.get(i).stereotype.id() != null) {
        changes.add(addressOf(after.get(i)) + ": stereotype \"" + nameOf(after.get(i)) + "\" gets its ID "
          + after.get(i).stereotype.id());
      }
    }
    SketchDiagramModel_V001 linksBefore = rewriter.read(storedSource);
    SketchDiagramModel_V001 linksAfter = rewriter.read(projected);
    if (linksBefore != null && linksAfter != null) {
      changes.addAll(links.changesOf(linksBefore.links(), linksAfter.links()));
    }
    return changes;
  }

  private static String nameOf(StereotypeBearer_V001 icon) {
    return StereotypeReference_V001.nameOf(icon.stereotype.text());
  }

  private static String addressOf(StereotypeBearer_V001 icon) {
    return icon.word + " " + icon.name;
  }
}
