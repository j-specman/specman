package classman.app;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramSerializer_V001;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.profile.FileStereotypeProfile;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.Scene;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.model.v001.shared.Visibility_V001;

import java.util.ArrayList;
import java.util.List;

/** The picture which shows what a stereotype looks like: a class with the stereotype, as a diagram would draw it. */
final class StereotypePreview {
  /** What the picture shows while the name is empty or can't be written, which is a problem the user is told of. */
  private static final String PLACEHOLDER_NAME = "Stereotype";

  private StereotypePreview() {
  }

  /** @param label the label of the stereotype, null if it shows its name
   * @param iconSvg the markup of the icon, null if there is none
   * @return the class Person with the stereotype, which has the label and the style */
  static Scene scene(String name, String label, String iconSvg, ElementStyleModel_V001 style) {
    String shownName = StereotypeReference_V001.isValidName(name) ? name : PLACEHOLDER_NAME;
    StereotypeModel_V001 entry = new StereotypeModel_V001(shownName, "00000000");
    entry.label = label;
    entry.iconSvg = iconSvg;
    entry.style = style.copy();
    DiagramRenderer renderer = new DiagramRenderer(ChangeColors.NONE, new FileStereotypeProfile(List.of(entry)),
      AppTexts.CLASS_DIAGRAM_ERROR);
    return renderer.render(new ClassDiagramSerializer_V001().serialize(diagramWith(shownName)));
  }

  private static ClassDiagramModel_V001 diagramWith(String stereotypeName) {
    ClassModel_V001 box = new ClassModel_V001("Person");
    box.stereotype = StereotypeReference_V001.textOf(stereotypeName);
    box.attributes.add(new AttributeModel_V001(Visibility_V001.PUBLIC, "name", "String", new ArrayList<>()));
    box.attributes.add(new AttributeModel_V001(Visibility_V001.PUBLIC, "email", "String", new ArrayList<>()));
    ClassDiagramModel_V001 diagram = new ClassDiagramModel_V001(null);
    diagram.elements.add(box);
    return diagram;
  }
}
