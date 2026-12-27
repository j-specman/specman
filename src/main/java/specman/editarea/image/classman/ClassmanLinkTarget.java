package specman.editarea.image.classman;

import specman.link.classman.ClassmanLink;
import specman.link.classman.ClassmanLinkProblem;
import specman.link.classman.ClassmanLinkReference;
import specman.link.classman.ClassmanLinkResolution;

import java.io.File;
import java.util.Objects;

import static specman.i18n.Messages.i18n;

/** What a linked diagram points to, and what the file had when it was last read or written, which tells whether the
 * user changed the diagram since. A diagram out of a model file has no file to write: Specman only reads it. */
final class ClassmanLinkTarget {
  private final String link;
  private final File file;
  private final String savedSource;
  private final boolean duplicate;
  private final String placeholderProblem;
  private final ModelFileDiagram modelFileDiagram;
  private final File watchedFile;
  private final boolean problemInModel;

  private ClassmanLinkTarget(String link, File file, String savedSource, boolean duplicate, String placeholderProblem,
                             ModelFileDiagram modelFileDiagram, File watchedFile, boolean problemInModel) {
    this.link = link;
    this.file = file;
    this.savedSource = savedSource;
    this.duplicate = duplicate;
    this.placeholderProblem = placeholderProblem;
    this.modelFileDiagram = modelFileDiagram;
    this.watchedFile = watchedFile;
    this.problemInModel = problemInModel;
  }

  /** @param link the link text which the model keeps */
  static ClassmanLinkTarget of(String link, ClassmanLinkResolution resolution) {
    boolean writable = resolution.isOk() && !resolution.isInModelFile();
    ModelFileDiagram modelFileDiagram = resolution.isInModelFile() ? new ModelFileDiagram(resolution.profile()) : null;
    File watchedFile = isLinkFile(resolution.file()) ? resolution.file() : null;
    return new ClassmanLinkTarget(link, writable ? resolution.file() : null,
      resolution.source() != null ? resolution.source() : "", false, placeholderProblemOf(resolution),
      modelFileDiagram, watchedFile, resolution.problem() != null && resolution.problem().isAboutModelContent());
  }

  private static boolean isLinkFile(File file) {
    return file != null && (ClassmanLink.isModelFile(file) || ClassmanLink.isDiagramFile(file));
  }

  /** A file which was read but has no diagram is not a placeholder: its content is shown as the problem of the diagram,
   * like for an embedded one. */
  private static String placeholderProblemOf(ClassmanLinkResolution resolution) {
    boolean fileHasNoDiagram = resolution.problem() == ClassmanLinkProblem.NOT_A_DIAGRAM;
    return resolution.isOk() || fileHasNoDiagram ? null : resolution.problemText();
  }

  /** @return the same target, whose file now has the source */
  ClassmanLinkTarget saved(String source) {
    return new ClassmanLinkTarget(link, file, source, duplicate, placeholderProblem, modelFileDiagram, watchedFile,
      problemInModel);
  }

  /** @return the same target as the one of a diagram which is not the first to link the file: it has no file to write */
  ClassmanLinkTarget asDuplicate() {
    return new ClassmanLinkTarget(link, null, savedSource, true, i18n("msg.classman.link.problem.duplicate"),
      modelFileDiagram, watchedFile, problemInModel);
  }

  /** @return how the diagram is shown if it comes out of a model file, null otherwise */
  ModelFileDiagram modelFileDiagram() { return modelFileDiagram; }

  /** @return the file the link leads to, even if it can't be shown, because it may be repaired by changing the file;
   * null if the link leads to no file of a kind which Classman reads */
  File watchedFile() { return watchedFile; }

  /** @return true if the diagram comes out of a model file, whose looks may change without its source changing */
  boolean isInModelFile() { return modelFileDiagram != null; }

  /** @return true if the target shows what the other one shows: the same diagram source, or the same problem */
  boolean showsSameAs(ClassmanLinkTarget other) {
    return savedSource.equals(other.savedSource) && Objects.equals(placeholderProblem, other.placeholderProblem);
  }

  String link() { return link; }

  /** @return true if the diagram can't be shown because of what the model file has or hasn't, not because the alias or
   * the file is missing: assigning another file to the alias wouldn't repair it */
  boolean isProblemInModel() { return problemInModel; }

  /** @return the alias the link names its file by, null if it names it otherwise or isn't a link at all */
  String alias() {
    try {
      ClassmanLinkReference reference = ClassmanLink.parse(link);
      return reference.hasAlias() ? reference.alias() : null;
    }
    catch (IllegalArgumentException notALink) {
      return null;
    }
  }

  /** @return the file the diagram is written to, null if the link doesn't lead to a class diagram or if another diagram
   * links the file as well: nothing is written then, so that a file which is no diagram is never overwritten and two
   * diagrams never overwrite each other */
  File file() { return file; }

  boolean isDuplicate() { return duplicate; }

  /** @return what keeps the diagram from being shown, in the language of the user, null if it is shown from its source.
   * A placeholder with the link is shown instead. */
  String placeholderProblem() { return placeholderProblem; }

  /** @return the text the file had when it was last read or written */
  String savedSource() { return savedSource; }
}
