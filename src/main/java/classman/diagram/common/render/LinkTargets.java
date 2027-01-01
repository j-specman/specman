package classman.diagram.common.render;

import classman.diagram.common.model.v001.LinkModel_V001;

/** Tells whether the diagram which a link of this document leads to exists where the diagrams are kept. A host without a
 * model of diagrams cannot tell, and takes every link as good. */
@FunctionalInterface
public interface LinkTargets {
  /** Every diagram is taken as existing. */
  LinkTargets ANY = id -> true;

  /** @return whether the model has a diagram with the ID */
  boolean knowsDiagram(String id);

  /** @return whether the link leads to a diagram of this document which does not exist; a link to anything else is never
   * broken, because nothing can tell */
  default boolean isBroken(LinkModel_V001 link) {
    String id = link.targetDiagramId();
    return id != null && !knowsDiagram(id);
  }
}
