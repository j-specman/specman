package classman.app;

import classman.diagram.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;

import java.util.ArrayList;
import java.util.List;
import static classman.diagram.kind.SketchDiagramKind.KIND_SKETCH;

/**
 * The icons of the sketch diagrams which show a stereotype of the profile. They don't lose the stereotype when it is
 * deleted: they stay, show the problem icon and keep their name, which brings the picture back if a stereotype of that
 * name is created again. They lose the ID only, which the new stereotype would not have.
 */
class StereotypeSketchIcons {
  private final ClassmanModel_LIMO model;
  private final Stereotype_LIMO stereotype;
  private final SketchStereotypeReferences_V001 references = new SketchStereotypeReferences_V001();

  StereotypeSketchIcons(ClassmanModel_LIMO model, Stereotype_LIMO stereotype) {
    this.model = model;
    this.stereotype = stereotype;
  }

  /** @return the sketch diagrams with icons which show the stereotype, like diagram "Context", one line for each. An icon
   * which shows it by its name only, after a stereotype of that name was created again, counts. */
  List<String> diagramsDescribed() {
    List<String> lines = new ArrayList<>();
    for (Diagram_LIMO diagram : sketchDiagrams()) {
      if (!references.describedUsersOfIdOrName(diagram.source.get(), stereotype.id(), stereotype.name.get()).isEmpty()) {
        lines.add("diagram \"" + diagram.name.get() + "\"");
      }
    }
    return lines;
  }

  /** Takes the ID of the stereotype off the icons. It doesn't make an undo step of its own, the caller composes it with
   * what else it does. */
  void dropId() {
    for (Diagram_LIMO diagram : sketchDiagrams()) {
      diagram.source.set(references.withoutIdKeepingText(diagram.source.get(), stereotype.id()));
    }
  }

  private List<Diagram_LIMO> sketchDiagrams() {
    return model.diagrams().stream().filter(diagram -> diagram.kind().equals(KIND_SKETCH)).toList();
  }
}
