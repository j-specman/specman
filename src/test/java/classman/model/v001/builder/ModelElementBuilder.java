package classman.model.v001.builder;

import classman.common.model.v001.AbstractElementModel_V001;

import java.util.List;

/** Builds one element of the model section of a .clm model: a package, class, relation or association class link. */
public interface ModelElementBuilder {
  AbstractElementModel_V001 build();

  /** @return the builders of the elements which lie in this one, with their parent set; they follow it in the model */
  default List<NodeBuilder> children() {
    return List.of();
  }

  /** @return the builders of the diagrams which lie in this element, with their parent set */
  default List<DiagramBuilder> diagrams() {
    return List.of();
  }
}
