package specman.editarea.image.classman;

import classman.diagram.kind.DiagramKinds;

/** The kinds of Classman diagram, with what Specman tells them. */
public final class ClassmanKinds {
  private static final DiagramKinds KINDS = new DiagramKinds(new SpecmanClassmanServices());

  private ClassmanKinds() {}

  public static DiagramKinds kinds() {
    return KINDS;
  }
}
