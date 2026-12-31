package classman.model.v001.shared.io;

import classman.ClassmanVersion;

/** The first line of every Classman file and of every diagram in it: a JSON comment with the version of Classman which
 * wrote it and the model class which describes the content. Readers skip it like any comment. */
public final class EnvelopeLine_V001 {
  private EnvelopeLine_V001() {}

  /** @param modelClass the root model class of the content, like ClassDiagramModel_V001 */
  public static String of(Class<?> modelClass) {
    return "// {\"classmanVersion\":\"" + ClassmanVersion.getVersion() + "\",\"modelType\":\"" + modelClass.getSimpleName() + "\"}";
  }
}
