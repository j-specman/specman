package classman.model.v001.builder;

import classman.common.model.v001.AbstractElementModel_V001;

/** Builds one element of the model section of a .clm model: a package, class, relation or association class link. */
public interface ModelElementBuilder {
  AbstractElementModel_V001 build();
}
