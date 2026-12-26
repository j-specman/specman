package classman.model.v001.builder;

import classman.model.v001.DiagramEnvelopeModel_V001;

/** Builds the envelope of a diagram around a source text: {@code new DiagramBuilder("aaaaaaaa", "classdiagram", "Name", source)}. */
public class DiagramBuilder {
  private final DiagramEnvelopeModel_V001 model;

  public DiagramBuilder(String id, String kind, String name, String source) {
    model = new DiagramEnvelopeModel_V001(kind, name, source);
    model.id = id;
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
