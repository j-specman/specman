package specman.ops;

import classman.model.v001.io.ClassmanModelParseException;
import specman.editarea.image.classman.LinkedClassmanDuplicates;
import specman.editarea.image.classman.LinkedClassmanImageEditArea;
import specman.link.LinkAliases;
import specman.link.classman.ClassmanDiagramEntry;
import specman.link.classman.ClassmanLink;
import specman.link.classman.ClassmanLinkChoice;
import specman.link.classman.ClassmanLinkResolution;
import specman.link.classman.ClassmanLinkResolver;
import specman.visitor.LinkedClassmanAreaCollector;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.List;

/** What the operations which link a Classman diagram to a file the user chose have in common. */
abstract class AbstractClassmanLinkOp extends AbstractSpecmanOp {

  AbstractClassmanLinkOp(SpecmanOpContext context) {
    super(context);
  }

  /** @return what the file has, if a new diagram can link it, see {@link #resolveLinkable(File, LinkedClassmanImageEditArea)} */
  ClassmanLinkResolution resolveLinkable(File file) {
    return resolveLinkable(file, null);
  }

  /** @param relinked the diagram which is to link another file, null for a new diagram. It doesn't count as one which
   *                  links its file already, so it may take the file it has with another link.
   * @return what the file has, if the diagram can link it: It has to have a class diagram, and no other diagram of the
   * document may link it. Otherwise null, and the user got told why. */
  ClassmanLinkResolution resolveLinkable(File file, LinkedClassmanImageEditArea relinked) {
    ClassmanLinkResolution resolution = new ClassmanLinkResolver().resolve(file);
    if (!resolution.isOk()) {
      fehler("msg.classman.file.invalid", file.getName(), resolution.problemText());
      return null;
    }
    List<LinkedClassmanImageEditArea> others =
      new ArrayList<>(LinkedClassmanAreaCollector.areasOf(context::traverseDiagram));
    others.remove(relinked);
    if (LinkedClassmanDuplicates.isLinkedBy(file, others)) {
      fehler("msg.classman.file.linked.already", file.getName());
      return null;
    }
    return resolution;
  }

  /** Lets the user choose a diagram of the model file and how the link names the file, in one dialog. No other diagram
   * of the document having linked the file is required, a model file has many diagrams and Specman only reads it.
   * @return the link and what it leads to, null if the user cancelled, or got told why the file or the diagram can't be
   * linked */
  ClassmanModelDiagramLink chooseModelDiagram(File modelFile) {
    ClassmanLinkResolver resolver = new ClassmanLinkResolver();
    List<ClassmanDiagramEntry> diagrams;
    try {
      diagrams = resolver.diagramsOf(modelFile);
    }
    catch (IOException | ClassmanModelParseException cantRead) {
      fehler("msg.classman.file.invalid", modelFile.getName(), cantRead.getMessage());
      return null;
    }
    if (diagrams.isEmpty()) {
      fehler("msg.classman.model.no.diagrams", modelFile.getName());
      return null;
    }
    ClassmanLinkChoice choice = context.askClassmanChoice(modelFile, diagrams);
    if (choice == null) {
      return null;
    }
    ClassmanLinkResolution resolution = resolver.resolveInModelFile(modelFile, choice.diagramId());
    if (!resolution.isOk()) {
      fehler("msg.classman.file.invalid", modelFile.getName(), resolution.problemText());
      return null;
    }
    LinkAliases.remember(modelFile, choice.location());
    return new ClassmanModelDiagramLink(
      ClassmanLink.of(choice.location(), choice.diagramId(), choice.diagramName()), resolution);
  }
}
