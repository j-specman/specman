package classman.diagram.sequencediagram.editor;

import classman.diagram.classdiagram.clipboard.ClassDiagramTransferable;
import classman.diagram.common.editor.CopyAndExport;
import classman.diagram.common.editor.DiagramCanvas;
import classman.diagram.common.editor.DropPoint;
import classman.diagram.common.editor.EditorTexts;
import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;

import javax.swing.JScrollPane;
import java.awt.Component;
import java.awt.Point;

/** What the buttons of the tool bar of the sequence diagram editor do to the editing, and to the window: the tools are
 * armed, what is dragged onto the diagram is put there, the diagram is zoomed, copied and exported. Whatever changes the
 * picture of the diagram is shown at once. */
class SequencePaletteActions implements SequencePaletteListener {
  private final SequenceDiagramEditing editing;
  private final DiagramCanvas canvas;
  private final JScrollPane scrollPane;
  private final SequenceTextEditor textEditor;
  private final Component window;
  private final CopyAndExport copyAndExport;
  private final Runnable showDiagram;

  /** @param window the window of the editor, which the dialogs of the export and the messages belong to
   * @param showDiagram shows the diagram and the selection as the editing has them now */
  SequencePaletteActions(SequenceDiagramEditing editing, DiagramCanvas canvas, JScrollPane scrollPane,
                         SequenceTextEditor textEditor, EditorTexts texts, Component window, Runnable showDiagram) {
    this.editing = editing;
    this.canvas = canvas;
    this.scrollPane = scrollPane;
    this.textEditor = textEditor;
    this.window = window;
    this.copyAndExport = new CopyAndExport(window, texts, canvas, "window.title.sequence", ClassDiagramTransferable::of);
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
  public void freeBoxDropped(Point screenPoint) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram != null) {
      editing.newFreeBox(inDiagram.x, inDiagram.y);
      showDiagram.run();
    }
  }

  /** Puts a free text where its button was dropped, if that is on the diagram, and lets the user type it. */
  @Override
  public void freeTextDropped(Point screenPoint) {
    Point inDiagram = DropPoint.diagramPointOf(scrollPane, canvas, screenPoint);
    if (inDiagram != null) {
      textEditor.startNewFreeText(inDiagram.x, inDiagram.y);
    }
  }

  @Override
  public void freeBoxToolToggled(FreeBoxTool tool) {
    editing.toggleFreeBoxTool(tool);
    showDiagram.run();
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

  @Override
  public void copied() {
    copyAndExport.copy(editing.plainScene(), editing.source());
  }

  @Override
  public void exported() {
    copyAndExport.export(editing.plainScene(), editing.source());
  }
}
