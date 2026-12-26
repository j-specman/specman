package classman.model.v001.builder;

import classman.model.v001.AbstractNodeModel_V001;

/** Builds an element of the model tree, which lies in a package: a package or a class. */
public interface NodeBuilder extends ModelElementBuilder {
  @Override
  AbstractNodeModel_V001 build();
}
