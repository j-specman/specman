package classman.diagram.common.profile;

import classman.model.v001.StereotypeModel_V001;

import java.util.List;

/** The profile as it stands in a model file, read once and never changed, for whoever shows diagrams of the file
 * without loading its model. */
public class FileStereotypeProfile extends StereotypeProfile {
  private final List<StereotypeModel_V001> entries;

  public FileStereotypeProfile(List<StereotypeModel_V001> entries) {
    this.entries = List.copyOf(entries);
  }

  @Override
  protected List<StereotypeModel_V001> entries() {
    return entries;
  }
}
