package specman.ops;

import specman.editarea.TextEditArea;
import specman.editarea.image.classman.ClassmanImageEditArea;
import specman.editarea.image.classman.ClassmanKinds;
import specman.editarea.image.classman.ClassmanSourceValidator;
import specman.editarea.image.SourceFileChoice;
import specman.editarea.image.plantuml.PlantUmlImageEditArea;
import specman.editarea.image.plantuml.PlantUmlSourceValidator;
import specman.editarea.image.SvgPicture;
import specman.editarea.image.SvgNotDisplayableException;
import specman.link.LinkAliases;
import specman.link.LinkLocation;
import specman.link.classman.ClassmanLink;
import specman.link.classman.ClassmanLinkResolution;
import specman.util.TextFiles;

import javax.imageio.ImageIO;
import javax.swing.SwingUtilities;
import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.util.Locale;

import static specman.i18n.Messages.i18n;


public class AddImageSpecmanOp extends AbstractClassmanLinkOp {
  public static final String EMPTY_PLANTUML = "@startuml\n\n@enduml";
  public static final String[] IMAGE_FILE_EXTENSIONS = {"jpg", "png", "gif", "bmp", "svg", ClassmanImageEditArea.FILE_EXTENSION};

  public AddImageSpecmanOp(SpecmanOpContext context) {
    super(context);
  }

  /** Asks the user for a file to take the diagram's source from. Without a file, the diagram starts empty. A file
   * with content PlantUML source must not have is refused, so no diagram with an invalid source ever gets into a spec. */
  public void addPlantUml() {
    TextEditArea lastFocused = getLastFocusedTextArea();
    if (lastFocused == null) {
      return;
    }
    SourceFileChoice choice = context.chooseSourceFile(PlantUmlImageEditArea.FILE_KIND, true);
    if (choice.isEmptyDiagram()) {
      addEmptyPlantUml(lastFocused);
    }
    else if (!choice.isCancelled()) {
      String source = readValidPlantUmlSource(choice.file());
      if (source != null) {
        lastFocused.addPlantUmlImage(source);
      }
    }
  }

  private void addEmptyPlantUml(TextEditArea lastFocused) {
    PlantUmlImageEditArea diagram = lastFocused.addPlantUmlImage(EMPTY_PLANTUML);
    // The diagram has to be laid out before the editor can be shown next to it
    SwingUtilities.invokeLater(diagram::startFirstEdit);
  }

  /** Asks the user for a file and replaces the source of the diagram by its content, which is subject to the same
   * rules as in {@link #addPlantUml()}. In change mode, the replacement is a change like any other source change. */
  public void importPlantUml(PlantUmlImageEditArea diagram) {
    SourceFileChoice choice = context.chooseSourceFile(PlantUmlImageEditArea.FILE_KIND, false);
    if (!choice.isCancelled()) {
      String source = readValidPlantUmlSource(choice.file());
      if (source != null) {
        diagram.changeSource(source);
      }
    }
  }

  /** @return the source in the file, or null if the user got told why it can't be used */
  private String readValidPlantUmlSource(File file) {
    try {
      String source = TextFiles.read(file);
      String problem = new PlantUmlSourceValidator().problemOf(source);
      if (problem != null) {
        fehler("msg.plantuml.file.invalid", file.getName(), problem);
        return null;
      }
      return source;
    }
    catch (IOException iox) {
      displayException(iox);
      return null;
    }
  }

  /** Asks the user for an image file and adds it after the text. Bitmaps are added as bitmaps, SVG files as
   * vector graphics, and the source of a Classman class diagram as a diagram. */
  public void addViaFileChooser() {
    TextEditArea lastFocused = getLastFocusedTextArea();
    if (lastFocused == null) {
      return;
    }
    File selectedFile = context.chooseImageFile();
    if (selectedFile != null && selectedFile.exists()) {
      try {
        if (isSvgFile(selectedFile)) {
          addSvg(lastFocused, selectedFile);
        }
        else if (isClassmanFile(selectedFile)) {
          addClassman(lastFocused, selectedFile);
        }
        else {
          lastFocused.addImage(ImageIO.read(selectedFile));
        }
      }
      catch (IOException iox) {
        displayException(iox);
      }
    }
  }

  private static boolean isSvgFile(File file) {
    return file.getName().toLowerCase(Locale.ROOT).endsWith(".svg");
  }

  private static boolean isClassmanFile(File file) {
    return ClassmanLink.isDiagramFile(file);
  }

  /** Asks the user for a file to take the diagram's source from. Without a file, the diagram starts empty, of the kind
   * which the user chose, and the user can enter its content right away. A file with a source which can't be drawn is
   * refused, so no diagram which fails to render ever gets into a spec. */
  public void addClassman() {
    TextEditArea lastFocused = getLastFocusedTextArea();
    if (lastFocused == null) {
      return;
    }
    SourceFileChoice choice = context.chooseSourceFile(ClassmanImageEditArea.FILE_KIND, true);
    if (choice.isEmptyDiagram()) {
      addEmptyClassman(lastFocused, choice.emptyDiagramKeyword());
    }
    else if (choice.isLinked()) {
      addLinkedClassman(lastFocused, choice.file());
    }
    else if (!choice.isCancelled()) {
      addClassman(lastFocused, choice.file());
    }
  }

  private void addEmptyClassman(TextEditArea lastFocused, String keyword) {
    ClassmanImageEditArea diagram = lastFocused.addClassmanImage(
      ClassmanKinds.kinds().kindWithKeyword(keyword).emptySource());
    // The diagram has to be laid out before the editor can be shown next to it
    SwingUtilities.invokeLater(diagram::startFirstEdit);
  }

  /** Links the diagram in the file instead of taking its source. The user is asked how the link names the file, whether
   * by an alias, which the file has already in the dialog, or by a path. A file which doesn't have a class diagram is
   * refused. Cancelling the dialog cancels the whole insertion. */
  private void addLinkedClassman(TextEditArea lastFocused, File file) {
    if (ClassmanLink.isModelFile(file)) {
      addLinkedModelDiagram(lastFocused, file);
      return;
    }
    ClassmanLinkResolution resolution = resolveLinkable(file);
    if (resolution == null) {
      return;
    }
    LinkLocation location = context.askClassmanLocation(file, resolution.diagramId(), resolution.diagramName());
    if (location == null) {
      return;
    }
    LinkAliases.remember(file, location);
    String link = ClassmanLink.of(location, resolution.diagramId(), resolution.diagramName());
    lastFocused.addLinkedClassmanImage(link, resolution);
  }

  /** The user chooses a diagram of the model file and how the link names the file. */
  private void addLinkedModelDiagram(TextEditArea lastFocused, File modelFile) {
    ClassmanModelDiagramLink chosen = chooseModelDiagram(modelFile);
    if (chosen != null) {
      lastFocused.addLinkedClassmanImage(chosen.link(), chosen.resolution());
    }
  }

  /** A file with a source which can't be drawn is refused, so no diagram which fails to render ever gets into a spec. */
  private void addClassman(TextEditArea lastFocused, File file) {
    String source = readValidClassmanSource(file);
    if (source != null) {
      lastFocused.addClassmanImage(source);
    }
  }

  /** Asks the user for a file and replaces the source of the diagram by its content, which is subject to the same
   * rules as for a new diagram. In change mode, the replacement is a change like any other source change. */
  public void importClassman(ClassmanImageEditArea diagram) {
    SourceFileChoice choice = context.chooseSourceFile(ClassmanImageEditArea.FILE_KIND, false);
    if (!choice.isCancelled()) {
      String source = readValidClassmanSource(choice.file());
      if (source != null) {
        diagram.changeSource(source);
      }
    }
  }

  /** @return the source in the file, or null if the user got told why it can't be used */
  private String readValidClassmanSource(File file) {
    try {
      String source = TextFiles.read(file);
      String problem = new ClassmanSourceValidator().problemOf(source);
      if (problem != null) {
        fehler("msg.classman.file.invalid", file.getName(), problem);
        return null;
      }
      return source;
    }
    catch (IOException iox) {
      displayException(iox);
      return null;
    }
  }

  /** A file which can't be displayed is refused, so no graphic which fails to render ever gets into a spec. */
  private void addSvg(TextEditArea lastFocused, File file) throws IOException {
    String source = TextFiles.read(file);
    try {
      new SvgPicture(source.getBytes(StandardCharsets.UTF_8));
    }
    catch (SvgNotDisplayableException notDisplayable) {
      String reason = notDisplayable.getMessage() != null ? notDisplayable.getMessage() : i18n("msg.svg.file.invalid.noreason");
      fehler("msg.svg.file.invalid", file.getName(), reason);
      return;
    }
    lastFocused.addSvgImage(source);
  }

}
