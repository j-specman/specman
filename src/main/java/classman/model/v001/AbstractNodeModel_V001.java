package classman.model.v001;

import classman.model.v001.shared.AbstractElementModel_V001;

/** Base of the elements which are nodes of the model tree and lie in a package: packages, classes, interfaces, enums and
 * diagrams. The packages are not nested in the text, each node names the package it lies in. */
public abstract class AbstractNodeModel_V001 extends AbstractElementModel_V001 {
    /** The ID of the package the element lies in, null if it lies directly under the root. */
    public String parentId;
}
