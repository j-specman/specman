package classman.app.tree;

import classman.diagram.classdiagram.editor.ClassEditorIcons;
import classman.diagram.common.editor.EditorIcons;
import classman.diagram.kind.ClassDiagramKind;
import classman.diagram.kind.SequenceDiagramKind;
import classman.diagram.kind.SketchDiagramKind;

import javax.swing.Icon;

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
  static final Icon CLASS_DIAGRAM = EditorIcons.read("classman/app/tree/icons/diagram-class.svg", SIZE);
  static final Icon SEQUENCE_DIAGRAM = EditorIcons.read("classman/app/tree/icons/diagram-sequence.svg", SIZE);
  static final Icon SKETCH_DIAGRAM = EditorIcons.read("classman/app/tree/icons/diagram-sketch.svg", SIZE);

  private TreeIcons() {
  }

  /** @return the icon of a diagram of the kind with the keyword, null if there is none for the kind */
  public static Icon diagramOfKind(String keyword) {
    return switch (keyword) {
      case ClassDiagramKind.KEYWORD -> CLASS_DIAGRAM;
      case SequenceDiagramKind.KEYWORD -> SEQUENCE_DIAGRAM;
      case SketchDiagramKind.KEYWORD -> SKETCH_DIAGRAM;
      default -> null;
    };
  }
}
