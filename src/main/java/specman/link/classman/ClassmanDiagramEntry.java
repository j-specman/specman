package specman.link.classman;

import classman.model.v001.DiagramEnvelopeModel_V001;

import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static specman.i18n.Messages.i18n;

/** A diagram of a model which the user can choose to link: its ID, the first word of its source, which tells its kind,
 * and its name. */
public final class ClassmanDiagramEntry {
  private final String id;
  private final String kind;
  private final String name;

  public ClassmanDiagramEntry(String id, String kind, String name) {
    this.id = id;
    this.kind = kind;
    this.name = name;
  }

  /** @return the entry for the head of a diagram, which is named by its ID if it has no name */
  public static ClassmanDiagramEntry of(DiagramEnvelopeModel_V001 head) {
    return new ClassmanDiagramEntry(head.id, head.kind, head.name != null ? head.name : head.id);
  }

  public String id() { return id; }

  /** @return the keyword of the kind, like {@code classdiagram} */
  public String kind() { return kind; }

  public String name() { return name; }

  /** @return the kind in the language of the user */
  public String kindText() {
    return kindText(kind);
  }

  /** @return the kind with the keyword in the language of the user, the keyword itself if it is none of the known kinds */
  public static String kindText(String keyword) {
    return switch (keyword) {
      case CLASS_KIND -> i18n("dialog.classman.diagram.kind.class");
      case SEQUENCE_KIND -> i18n("dialog.classman.diagram.kind.sequence");
      case SKETCH_KIND -> i18n("dialog.classman.diagram.kind.sketch");
      default -> keyword;
    };
  }
}
