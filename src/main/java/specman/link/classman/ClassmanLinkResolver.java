package specman.link.classman;

import classman.diagram.common.profile.FileStereotypeProfile;
import classman.diagram.kind.DiagramHeader;
import classman.model.v001.DiagramEnvelopeModel_V001;
import classman.model.v001.io.ClassmanModelParseException;
import classman.model.v001.io.ClmFileExcerpts;
import specman.link.LinkLocation;
import specman.util.TextFiles;

import java.io.File;
import java.io.IOException;
import java.util.List;

import static specman.editarea.image.classman.ClassmanKinds.kinds;

/** Follows a Classman link to the diagram file and reads it, without any user interface: for the area which shows the
 * diagram as well as for the sanitizer. Only a file with the extension of diagram files is read, and it has to be a
 * diagram of a form which Classman knows. */
public final class ClassmanLinkResolver {
  private final File baseDirectory;

  /** For links in no document in particular: A relative path starts in the working directory. */
  public ClassmanLinkResolver() {
    this(null);
  }

  /** @param documentFile the document which contains the links, null if it has no file. A relative path starts in the
   * directory of the document, see {@link LinkLocation#baseDirectoryOf(File)}. */
  public ClassmanLinkResolver(File documentFile) {
    this.baseDirectory = LinkLocation.baseDirectoryOf(documentFile);
  }

  /** @return what the link leads to. A link whose alias nobody knows leads nowhere. */
  public ClassmanLinkResolution resolve(String linkText) {
    ClassmanLinkReference reference;
    try {
      reference = ClassmanLink.parse(linkText);
    }
    catch (IllegalArgumentException notALink) {
      return ClassmanLinkResolution.broken(null, ClassmanLinkProblem.NOT_A_LINK, linkText);
    }
    File file = reference.location().resolve(baseDirectory);
    if (file == null) {
      return ClassmanLinkResolution.broken(null, ClassmanLinkProblem.ALIAS_UNKNOWN, reference.alias());
    }
    if (ClassmanLink.isModelFile(file)) {
      return resolveInModelFile(file, reference.diagramId());
    }
    return resolve(file);
  }

  /** @return what the file has, taken as the file which a link leads to. A model file needs the ID of the diagram,
   * which a link tells, so it isn't one here. */
  public ClassmanLinkResolution resolve(File file) {
    if (!ClassmanLink.isDiagramFile(file)) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.WRONG_EXTENSION, file.getPath());
    }
    if (!file.isFile()) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.FILE_MISSING, file.getPath());
    }
    String source;
    try {
      source = TextFiles.read(file);
    }
    catch (IOException e) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.UNREADABLE, e.getMessage());
    }
    return resolveSource(file, source);
  }

  /** @return the diagrams of the model file in the order of the file, which the user can choose from to link one of them.
   * Only the head of each is read, see {@link ClmFileExcerpts#diagramHeads()}.
   * @throws IOException if the file can't be read
   * @throws ClassmanModelParseException if the file isn't a model file */
  public List<ClassmanDiagramEntry> diagramsOf(File modelFile) throws IOException, ClassmanModelParseException {
    return new ClmFileExcerpts(ModelFileTexts.of(modelFile)).diagramHeads().stream()
      .map(ClassmanDiagramEntry::of).toList();
  }

  /** Takes the profile and the one diagram out of the text of the file, and reads nothing else of it.
   * @return what the diagram with the ID in the model file is, to show or to link */
  public ClassmanLinkResolution resolveInModelFile(File file, String diagramId) {
    if (!file.isFile()) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.FILE_MISSING, file.getPath());
    }
    if (diagramId == null) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.DIAGRAM_ID_MISSING, file.getPath());
    }
    String text;
    try {
      text = ModelFileTexts.of(file);
    }
    catch (IOException e) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.UNREADABLE, e.getMessage());
    }
    try {
      ClmFileExcerpts excerpts = new ClmFileExcerpts(text);
      FileStereotypeProfile profile = new FileStereotypeProfile(excerpts.profile());
      DiagramEnvelopeModel_V001 diagram = excerpts.diagram(diagramId);
      if (diagram == null) {
        return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.DIAGRAM_NOT_IN_MODEL, diagramId);
      }
      return resolveDiagramInModel(file, diagram, diagramId, profile);
    }
    catch (ClassmanModelParseException notAModel) {
      return ClassmanLinkResolution.broken(file, ClassmanLinkProblem.NOT_A_MODEL, notAModel.getMessage());
    }
  }

  private ClassmanLinkResolution resolveDiagramInModel(File file, DiagramEnvelopeModel_V001 diagram, String diagramId,
                                                       FileStereotypeProfile profile) {
    try {
      kinds().headerOf(diagram.source);
      return ClassmanLinkResolution.okInModel(file, diagram.source, diagramId, diagram.name, profile);
    }
    catch (IllegalArgumentException problem) {
      return ClassmanLinkResolution.invalid(file, diagram.source, problem.getMessage());
    }
  }

  private ClassmanLinkResolution resolveSource(File file, String source) {
    try {
      DiagramHeader diagram = kinds().headerOf(source);
      return ClassmanLinkResolution.ok(file, source, diagram.id, diagram.name);
    }
    catch (IllegalArgumentException problem) {
      return ClassmanLinkResolution.invalid(file, source, problem.getMessage());
    }
  }
}
