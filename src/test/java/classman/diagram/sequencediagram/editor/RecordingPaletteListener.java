package classman.diagram.sequencediagram.editor;

import classman.diagram.common.editor.shape.FreeBoxTool;
import classman.diagram.sequencediagram.model.v001.FragmentOperator_V001;
import classman.diagram.sequencediagram.model.v001.LifelineKind_V001;
import classman.diagram.sequencediagram.model.v001.MessageKind_V001;

import java.awt.Point;
import java.util.ArrayList;
import java.util.List;

/** Writes down what the buttons of the palette did, for tests. */
class RecordingPaletteListener implements SequencePaletteListener {
  final List<String> calls = new ArrayList<>();

  @Override
  public void lifelineDropped(LifelineKind_V001 kind, Point screenPoint) {
    calls.add("lifelineDropped " + kind);
  }

  @Override
  public void noteDropped(Point screenPoint) {
    calls.add("noteDropped");
  }

  @Override
  public void freeBoxDropped(Point screenPoint) {
    calls.add("freeBoxDropped");
  }

  @Override
  public void freeTextDropped(Point screenPoint) {
    calls.add("freeTextDropped");
  }

  @Override
  public void freeBoxToolToggled(FreeBoxTool tool) {
    calls.add("freeBoxToolToggled " + tool);
  }

  @Override
  public void dragSourcePressed() {
    calls.add("dragSourcePressed");
  }

  @Override
  public void messageToolToggled(MessageKind_V001 kind) {
    calls.add("messageToolToggled " + kind);
  }

  @Override
  public void messageToolChosen(MessageKind_V001 kind) {
    calls.add("messageToolChosen " + kind);
  }

  @Override
  public void specialToolToggled(SpecialMessageTool tool) {
    calls.add("specialToolToggled " + tool);
  }

  @Override
  public void specialToolChosen(SpecialMessageTool tool) {
    calls.add("specialToolChosen " + tool);
  }

  @Override
  public void fragmentToolToggled(FragmentOperator_V001 operator) {
    calls.add("fragmentToolToggled " + operator);
  }

  @Override
  public void fragmentOperatorChosen(FragmentOperator_V001 operator) {
    calls.add("fragmentOperatorChosen " + operator);
  }

  @Override
  public void anchorToolToggled() {
    calls.add("anchorToolToggled");
  }

  @Override
  public void formatPainterToggled() {
    calls.add("formatPainterToggled");
  }

  @Override
  public void zoomedIn() {
    calls.add("zoomedIn");
  }

  @Override
  public void zoomedOut() {
    calls.add("zoomedOut");
  }

  @Override
  public void copied() {
    calls.add("copied");
  }

  @Override
  public void exported() {
    calls.add("exported");
  }
}
