package classman.model.v001.builder;

import classman.model.v001.PackageModel_V001;

import java.util.ArrayList;
import java.util.List;

/** Builds a package: {@code new PackageBuilder("Core").add(new ClassBuilder("Kunde"))}. Unlike in the file, the packages
 * are nested here: what is added lies in the package, and the model builder gives it the parent. A package which others
 * refer to gets its ID. */
public class PackageBuilder implements NodeBuilder {
  private final PackageModel_V001 model;
  private final List<NodeBuilder> children = new ArrayList<>();
  private final List<DiagramBuilder> diagrams = new ArrayList<>();

  public PackageBuilder(String name) {
    this(name, GeneratedIds.next());
  }

  public PackageBuilder(String name, String id) {
    model = new PackageModel_V001(name);
    model.id = id;
  }

  /** The package lies in the package with the ID, for the one who builds the tree flat. */
  public PackageBuilder in(String parentId) {
    model.parentId = parentId;
    return this;
  }

  public PackageBuilder add(NodeBuilder child) {
    children.add(child);
    return this;
  }

  public PackageBuilder add(DiagramBuilder diagram) {
    diagrams.add(diagram);
    return this;
  }

  @Override
  public List<NodeBuilder> children() {
    for (NodeBuilder child : children) {
      child.build().parentId = model.id;
    }
    return children;
  }

  @Override
  public List<DiagramBuilder> diagrams() {
    for (DiagramBuilder diagram : diagrams) {
      diagram.build().parentId = model.id;
    }
    return diagrams;
  }

  @Override
  public PackageModel_V001 build() {
    return model;
  }
}
