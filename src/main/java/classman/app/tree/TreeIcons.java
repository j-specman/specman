package classman.app.tree;

import classman.diagram.classdiagram.editor.ClassEditorIcons;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.common.render.DiagramKindIcons;

import javax.swing.Icon;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;

/** The icons of the elements in the trees. */
public final class TreeIcons {
  static final int SIZE = 16;

  public static final Icon PACKAGE = EditorIcons.read("classman/app/tree/icons/package.svg", SIZE);
  /** The title of the profile: a folder with the angle brackets of a stereotype. */
  static final Icon PROFILE = EditorIcons.read("classman/app/tree/icons/profile.svg", SIZE);
  /** The icon of the palette of the class diagram editor, made smaller. */
  public static final Icon CLASS = EditorIcons.read(ClassEditorIcons.CLASS, SIZE);
  public static final Icon ENUM = EditorIcons.read("classman/app/tree/icons/enum.svg", SIZE);
  public static final Icon INTERFACE = EditorIcons.read("classman/app/tree/icons/interface.svg", SIZE);
  static final Icon STEREOTYPE = EditorIcons.read("classman/app/tree/icons/stereotype.svg", SIZE);
  static final Icon CLASS_DIAGRAM = EditorIcons.read(DiagramKindIcons.CLASS_DIAGRAM_RESOURCE, SIZE);
  static final Icon SEQUENCE_DIAGRAM = EditorIcons.read(DiagramKindIcons.SEQUENCE_DIAGRAM_RESOURCE, SIZE);
  static final Icon SKETCH_DIAGRAM = EditorIcons.read(DiagramKindIcons.SKETCH_DIAGRAM_RESOURCE, SIZE);

  private TreeIcons() {
  }

  /** @return the icon of a diagram of the kind with the keyword, null if there is none for the kind */
  public static Icon diagramOfKind(String keyword) {
    return switch (keyword) {
      case CLASS_KIND -> CLASS_DIAGRAM;
      case SEQUENCE_KIND -> SEQUENCE_DIAGRAM;
      case SKETCH_KIND -> SKETCH_DIAGRAM;
      default -> null;
    };
  }
}
