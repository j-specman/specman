package classman.model.v001.builder;

import classman.model.v001.PackageModel_V001;

/** Builds a package: {@code new PackageBuilder("Core", "22220000").in("11110000")}. */
public class PackageBuilder implements ModelElementBuilder {
  private final PackageModel_V001 model;

  public PackageBuilder(String name, String id) {
    model = new PackageModel_V001(name);
    model.id = id;
  }

  /** The package lies in the package with the ID. */
  public PackageBuilder in(String parentId) {
    model.parentId = parentId;
    return this;
  }

  @Override
  public PackageModel_V001 build() {
    return model;
  }
}
