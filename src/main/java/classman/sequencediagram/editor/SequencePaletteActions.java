package classman.sequencediagram.editor;

import classman.classdiagram.clipboard.ClassDiagramClipboardContent;
import classman.classdiagram.clipboard.ClassDiagramTransferable;
import classman.common.editor.DiagramCanvas;
import classman.common.editor.DiagramExporter;
import classman.common.editor.DropPoint;
import classman.common.editor.EditorTexts;
import classman.common.editor.ExportFileChooser;
import classman.common.render.SceneBitmap;
import classman.sequencediagram.model.v001.FragmentOperator_V001;
import classman.sequencediagram.model.v001.LifelineKind_V001;
import classman.sequencediagram.model.v001.MessageKind_V001;

import javax.swing.JOptionPane;
import javax.swing.JScrollPane;
import java.awt.Component;
import java.awt.Point;
import java.awt.Toolkit;
import java.io.File;
import java.io.IOException;

/** What the buttons of the tool bar of the sequence diagram editor do to the editing, and to the window: the tools are
 * armed, what is dragged onto the diagram is put there, the diagram is zoomed, copied and exported. Whatever changes the
 * picture of the diagram is shown at once. */
class SequencePaletteActions implements SequencePaletteListener {
  private final SequenceDiagramEditing editing;
  private final DiagramCanvas canvas;
  private final JScrollPane scrollPane;
  private final SequenceTextEditor textEditor;
  private final EditorTexts texts;
  private final Component window;
  private final Runnable showDiagram;

  /** @param window the window of the editor, which the dialogs of the export and the messages belong to
   * @param showDiagram shows the diagram and the selection as the editing has them now */
  SequencePaletteActions(SequenceDiagramEditing editing, DiagramCanvas canvas, JScrollPane scrollPane,
                         SequenceTextEditor textEditor, EditorTexts texts, Component window, Runnable showDiagram) {
    this.editing = editing;
    this.canvas = canvas;
    this.scrollPane = scrollPane;
    this.textEditor = textEditor;
    this.texts = texts;
    this.window = window;
    this.showDiagram = showDiagram;
  }

  /** Puts a new lifeline where the lifeline button was dropped, if that is on the diagram, and lets the user type its
   * name. Only the place sideways counts, the heads of the lifelines stand in a row at the top. */
  @Override
  public void lifelineDropped(LifelineKind_V001 kind, Point screenPoint) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram != null) {
      textEditor.startNewLifeline(inDiagram.x, kind);
    }
  }

  /** Puts a new note where the note button was dropped, if that is on the diagram, and lets the user type its text. */
  @Override
  public void noteDropped(Point screenPoint) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram != null) {
      textEditor.startNewNote(inDiagram.x, inDiagram.y);
    }
  }

  @Override
  public void dragSourcePressed() {
    editing.disarmTool();
    showDiagram.run();
  }

  @Override
  public void messageToolToggled(MessageKind_V001 kind) {
    editing.toggleMessageTool(kind);
    showDiagram.run();
  }

  @Override
  public void messageToolChosen(MessageKind_V001 kind) {
    editing.armMessageTool(kind);
    showDiagram.run();
  }

  @Override
  public void specialToolToggled(SpecialMessageTool tool) {
    editing.toggleSpecialTool(tool);
    showDiagram.run();
  }

  @Override
  public void specialToolChosen(SpecialMessageTool tool) {
    editing.armSpecialTool(tool);
    showDiagram.run();
  }

  @Override
  public void fragmentToolToggled(FragmentOperator_V001 operator) {
    editing.toggleFragmentTool(operator);
    showDiagram.run();
  }

  @Override
  public void fragmentOperatorChosen(FragmentOperator_V001 operator) {
    editing.armFragmentTool(operator);
    showDiagram.run();
  }

  @Override
  public void anchorToolToggled() {
    editing.toggleAnchorTool();
    showDiagram.run();
  }

  @Override
  public void formatPainterToggled() {
    editing.toggleFormatPainter();
    showDiagram.run();
  }

  @Override
  public void zoomedIn() {
    canvas.zoomIn();
  }

  @Override
  public void zoomedOut() {
    canvas.zoomOut();
  }

  /** Puts the diagram on the clipboard in the zoom which is set now, without the marks of the editing: as a picture,
   * and as source for pasting it as a diagram. */
  @Override
  public void copied() {
    try {
      Toolkit.getDefaultToolkit().getSystemClipboard().setContents(
        new ClassDiagramTransferable(new ClassDiagramClipboardContent(editing.source()),
          SceneBitmap.of(editing.plainScene(), canvas.zoom())), null);
    }
    catch (IllegalStateException clipboardIsBusy) {
      JOptionPane.showMessageDialog(window, texts.get("copy.failed"), texts.get("window.title.sequence"),
        JOptionPane.ERROR_MESSAGE);
    }
  }

  /** Asks for a file and writes the diagram to it in the zoom which is set now, without the marks of the editing. */
  @Override
  public void exported() {
    ExportFileChooser chooser = new ExportFileChooser(texts);
    File file = chooser.choose(window);
    if (file == null) {
      return;
    }
    try {
      new DiagramExporter(editing.plainScene(), canvas.zoom(), editing.source()).write(chooser.format(), file);
    }
    catch (IOException problem) {
      JOptionPane.showMessageDialog(window, texts.get("export.failed") + "\n" + problem.getMessage(),
        texts.get("export.title"), JOptionPane.ERROR_MESSAGE);
    }
  }
}
