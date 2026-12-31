package specman.ops;

import specman.ChangeSet;
import specman.EditorI;
import specman.ScrollPause;
import specman.SpaltenResizer;
import specman.Specman;
import specman.editarea.EditContainer;
import specman.editarea.image.SourceFileChoice;
import specman.editarea.image.SourceFileKind;
import specman.editarea.image.classman.LinkedChangesAnswer;
import specman.link.LinkLocation;
import specman.link.classman.ClassmanDiagramEntry;
import specman.link.classman.ClassmanLinkChoice;
import specman.metatag.generic.config.MetaTagConfig;
import specman.model.v002.PdfExportOptionsModel_V002;
import specman.view.AbstractSchrittView;
import specman.view.SchrittSequenzView;

import java.awt.Container;
import java.awt.Image;
import java.io.File;
import java.util.List;
import javax.swing.JPanel;
import javax.swing.JScrollPane;

/**
 * Interface for operations extracted from the {@link Specman} monolith.
 * Extends {@link EditorI} so that all editor operations are available to ops
 * without duplication. Additional methods cover internal state access needed
 * only by ops, not by view components.
 */
public interface SpecmanOpContext extends EditorI {

  void diagrammLaden();
  void diagrammNeu();
  void initEmptyDiagram();
  void diagrammSpeichern(boolean dateiauswahlErzwingen);
  void exportAsPDF();
  void exportAsGraphviz();
  void navigateToLinkInClipboard();
  /** Asks the user which file the alias of a link stands for, null if the user doesn't choose any.
   * @param suggestedFile the file the user is offered as the probable answer, null if there is none */
  File chooseFileForAlias(String alias, File suggestedFile);
  /** Asks the user which Classman diagram file the alias of a link stands for, null if the user doesn't choose any. */
  File chooseClassmanFileForAlias(String alias);
  /** Asks the user for the Classman diagram file which a link is to lead to, null if the user doesn't choose any. */
  File chooseClassmanFile();
  /** Asks the user for a file with the source of a diagram of the given kind.
   * @param emptyDiagramOffered whether the user may also choose to start with an empty diagram instead, which is
   *                            only possible when creating a new diagram
   * @return the chosen file, or the choice to start empty (if offered), or the choice to cancel */
  SourceFileChoice chooseSourceFile(SourceFileKind kind, boolean emptyDiagramOffered);
  /** Asks the user how the link to a Classman diagram names its file: by an alias, or by one of the paths. The path
   * relative to the document is only on offer if the document has been saved.
   * @param diagramId the ID of the diagram in the file, null if it has none
   * @param diagramName the name of the diagram in the file, null if it has none
   * @return how the link names the file, null if the user cancels */
  LinkLocation askClassmanLocation(File file, String diagramId, String diagramName);
  /** Asks the user which diagram of a model file to link, and how the link names the file, in one dialog.
   * @param diagrams the diagrams of the model, in the order of the file
   * @return the choice, null if the user cancels */
  ClassmanLinkChoice askClassmanChoice(File modelFile, List<ClassmanDiagramEntry> diagrams);
  /** Tells the user that an operation of change mode would change linked diagrams, and asks whether to go on, and
   * whether to change them.
   * @param count the number of linked diagrams with marks of the change set */
  LinkedChangesAnswer askAboutLinkedChanges(int count, String changeSetName);
  /** Asks the user for an image file, null if the user doesn't choose any. */
  File chooseImageFile();
  /** Starts another Specman instance, which follows the link. */
  void openInNewInstance(String link);
  /** Hands the web or mail address to the system, which opens it with the user's browser or mail program. */
  void openInBrowser(String address);
  void exit();
  void openSettings();
  void openAbout();
  void openAliases();
  void setMetaTagConfigs(List<MetaTagConfig> configs);
  boolean hasUnsavedChanges();
  void markAsUnsavedWorkingCopy();
  void notifyWorkingCopyInitialized(long timestamp);
  void zusammenklappenFuerReview();
  void alleSchritteKlappen(boolean zuklappen);
  void showMessage(String messageKey, Object... args);
  void showToast(String briefMessage, String detailMessage);
  void dropWelcomeMessage();
  void fehler(String messageKey, Object... args);
  void displayException(Exception e);
  Container getArbeitsbereich();
  void scrollBy(int delta);
  JScrollPane getScrollPane();
  SpaltenResizer getBreitenAnpasser();
  void setDiagrammDatei(File file);
  void addRecentFile(File file);
  PdfExportOptionsModel_V002 getPdfExportOptions();
  void clearFocusHistory();
  void resetPdfExportChooser();
  void setChangeModeEnabled(boolean enabled);
  void setZoomFaktor(int prozent);
  void zoomFaktorAnzeigeAktualisieren(int prozent);
  void setDiagrammbreite(int breite);
  void setPdfExportOptions(PdfExportOptionsModel_V002 options);
  void setHauptSequenz(SchrittSequenzView seq);
  void hauptSequenzInitialisieren();
  void setDiagrammName(String name);
  ScrollPause pauseScrolling();
  void discardAllUndoEdits();
  void updateChangeSet(ChangeSet changeSet);
  String getDiagrammName();
  int getDiagrammbreite();
  void newStepPostInit(AbstractSchrittView newStep);
  JPanel getHauptSequenzContainer();
  Image createDiagramImage(int width, int height);
  EditContainer getIntro();
  EditContainer getOutro();
  SchrittSequenzView getHauptSequenz();

}
