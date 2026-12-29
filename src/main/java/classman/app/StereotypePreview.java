package classman.app;

import classman.diagram.classdiagram.model.v001.ClassDiagramModel_V001;
import classman.diagram.classdiagram.model.v001.ClassModel_V001;
import classman.diagram.classdiagram.model.v001.io.ClassDiagramSerializer_V001;
import classman.diagram.classdiagram.render.DiagramRenderer;
import classman.diagram.common.profile.FileStereotypeProfile;
import classman.diagram.common.render.ChangeColors;
import classman.diagram.common.render.ProblemIcon;
import classman.diagram.common.render.Scene;
import classman.diagram.common.render.SceneVectorImage;
import classman.diagram.common.render.VectorImage;
import classman.model.v001.StereotypeModel_V001;
import classman.model.v001.shared.AttributeModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StereotypeReference_V001;
import classman.model.v001.shared.Visibility_V001;

import java.util.ArrayList;
import java.util.List;

/** The picture which shows what a stereotype looks like: a class with the stereotype, as a diagram would draw it, or the
 * icon alone for a stereotype which is a sketch icon. */
final class StereotypePreview {
  /** What the picture shows while the name is empty or can't be written, which is a problem the user is told of. */
  private static final String PLACEHOLDER_NAME = "Stereotype";
  /** The size of an icon which the sketch editor creates. */
  private static final double SKETCH_ICON_SIZE = 24;
  private static final double LARGE_ICON_FACTOR = 3;
  private static final double ICON_GAP = 16;

  private StereotypePreview() {
  }

  /** @param label the label of the stereotype, null if it has none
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

  /** @param iconSvg the markup of the icon, null if there is none
   * @return the icon alone as a sketch draws it, in the size a sketch gives a new icon and in a larger one, nothing if
   * there is no icon, the icon which says so if the SVG can't be shown */
  static Scene sketchIconScene(String iconSvg) {
    if (iconSvg == null) {
      return new Scene(List.of(), 0, 0, SKETCH_ICON_SIZE, SKETCH_ICON_SIZE);
    }
    VectorImage image = showable(iconSvg);
    double largeSize = SKETCH_ICON_SIZE * LARGE_ICON_FACTOR;
    return new Scene(List.of(new SceneVectorImage(0, largeSize - SKETCH_ICON_SIZE, SKETCH_ICON_SIZE, SKETCH_ICON_SIZE,
      image), new SceneVectorImage(SKETCH_ICON_SIZE + ICON_GAP, 0, largeSize, largeSize, image)),
      0, 0, SKETCH_ICON_SIZE + ICON_GAP + largeSize, largeSize);
  }

  private static VectorImage showable(String iconSvg) {
    try {
      return VectorImage.of(iconSvg);
    }
    catch (IllegalArgumentException notShowable) {
      return ProblemIcon.get();
    }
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
