package classman.model.v001.builder;

import classman.model.v001.DiagramEnvelopeModel_V001;

/** Builds the envelope of a diagram around a source text: {@code new DiagramBuilder("classdiagram", "Name", source)}. A
 * diagram whose name doesn't matter to the test is built without one and is named {@value #DEFAULT_NAME}. */
public class DiagramBuilder {
  static final String DEFAULT_NAME = "Diagram";

  private final DiagramEnvelopeModel_V001 model;

  public DiagramBuilder(String kind, String source) {
    this(kind, DEFAULT_NAME, source);
  }

  public DiagramBuilder(String kind, String name, String source) {
    model = new DiagramEnvelopeModel_V001(kind, name, source);
    model.id = GeneratedIds.next();
  }

  /** The diagram gets this ID instead of a generated one, for a test which refers to it. */
  public DiagramBuilder id(String id) {
    model.id = id;
    return this;
  }

  /** The diagram lies in the package with the ID. */
  public DiagramBuilder in(String parentId) {
    model.parentId = parentId;
    return this;
  }

  public DiagramEnvelopeModel_V001 build() {
    return model;
  }
}
