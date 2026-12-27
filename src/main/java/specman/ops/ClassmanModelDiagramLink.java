package specman.ops;

import specman.link.classman.ClassmanLinkResolution;

/** A link to a diagram of a model file which the user composed, and what it leads to. */
final class ClassmanModelDiagramLink {
  private final String link;
  private final ClassmanLinkResolution resolution;

  ClassmanModelDiagramLink(String link, ClassmanLinkResolution resolution) {
    this.link = link;
    this.resolution = resolution;
  }

  String link() { return link; }

  ClassmanLinkResolution resolution() { return resolution; }
}
