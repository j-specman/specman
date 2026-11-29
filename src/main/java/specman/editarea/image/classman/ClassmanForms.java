package specman.editarea.image.classman;

import classman.form.DiagramForms;

/** The forms of Classman diagram, with what Specman tells them. */
public final class ClassmanForms {
  private static final DiagramForms FORMS = new DiagramForms(new SpecmanClassmanServices());

  private ClassmanForms() {}

  public static DiagramForms forms() {
    return FORMS;
  }
}
