package classman.app;

import classman.diagram.classdiagram.model.v001.change.StereotypeReferences_V001;
import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.kind.DiagramKinds;
import classman.model.live.Classifier_LIMO;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.v001.shared.ClassKind_V001;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static classman.diagram.kind.ClassDiagramKind.CLASS_KIND;
import static classman.diagram.kind.SequenceDiagramKind.SEQUENCE_KIND;
import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** A link in a diagram leads to another diagram of the model, which the host shows. */
class StandaloneHostLinkTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private ClassmanModel_LIMO model;
  private Diagram_LIMO overview;
  private Diagram_LIMO sequence;
  private Classifier_LIMO account;
  private StandaloneClassHost host;
  private final List<String> opened = new ArrayList<>();

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Bank", new Random(3));
    account = model.createClassifier(model.root(), "11111111", ClassKind_V001.CLASS, "A");
    sequence = model.createDiagram(model.root(), SEQUENCE_KIND, "Open account",
      "sequencediagram {\n  lifeline A (22222222) at(40)\n}");
    overview = model.createDiagram(model.root(), CLASS_KIND, "Overview",
      "classdiagram {\n  class A (11111111) at(10, 60)\n  link (c1c1c1c1) at(200, 60) <<sequencediagram>> \"classman://#"
        + sequence.id() + ",Open account\"\n}");
    host = new StandaloneClassHost(model, overview,
      new StereotypeTranslation(new ProfileStereotypes(model), new StereotypeReferences_V001()));
    host.whenOpeningDiagram(opened::add);
  }

  /** A diagram of the model can be opened, anything else can't. */
  @Test
  void onlyDiagramsCanBeOpened() {
    assertTrue(host.canOpenDiagram(sequence.id()));
    assertFalse(host.canOpenDiagram(account.id()));
    assertFalse(host.canOpenDiagram("99999999"));
  }

  /** The host knows the diagrams of the model, and nothing else. */
  @Test
  void knowsOnlyDiagramsOfTheModel() {
    assertTrue(host.knowsDiagram(sequence.id()));
    assertFalse(host.knowsDiagram(account.id()));
    assertFalse(host.knowsDiagram("99999999"));
  }

  /** Opening asks the window to show the diagram. */
  @Test
  void openingShowsTheDiagram() {
    host.openDiagram(sequence.id());

    assertEquals(List.of(sequence.id()), opened);
  }

  /** What isn't a diagram of the model is not passed on. */
  @Test
  void unknownDiagramIsNotOpened() {
    host.openDiagram("99999999");
    host.openDiagram(account.id());

    assertTrue(opened.isEmpty());
  }

  /** The editor shows the name which the target has now. */
  @Test
  void linkShowsCurrentNameOfItsTarget() {
    sequence.name.set("Open a new account");

    assertTrue(host.source().contains("classman://#" + sequence.id() + ",Open a new account"), host.source());
  }

  /** A diagram which is renamed is drawn anew where a link leads to it, so that the link shows the new name at once. */
  @Test
  void renamingTheTargetRedrawsTheClassDiagram() {
    AtomicInteger redraws = new AtomicInteger();
    host.whenSourceChanged(redraws::incrementAndGet);

    sequence.name.set("Open a new account");

    assertEquals(1, redraws.get());
  }

  /** A sequence diagram shows the name of the target of its link and is drawn anew when it changes. */
  @Test
  void sequenceDiagramFollowsTheNameOfTheTarget() {
    Diagram_LIMO other = model.createDiagram(model.root(), SEQUENCE_KIND, "Close account",
      "sequencediagram {\n  lifeline A (22222222) at(40)\n  link (c1c1c1c1) at(200, 60) <<classdiagram>> \"classman://#"
        + overview.id() + ",Overview\"\n}");
    StandaloneSequenceHost sequenceHost = new StandaloneSequenceHost(model, other, translationOf(SEQUENCE_KIND));
    AtomicInteger redraws = new AtomicInteger();
    sequenceHost.whenSourceChanged(redraws::incrementAndGet);

    overview.name.set("Accounts");

    assertEquals(1, redraws.get());
    assertTrue(sequenceHost.source().contains("classman://#" + overview.id() + ",Accounts"), sequenceHost.source());
  }

  /** A sketch diagram shows the name of the target of its link and is drawn anew when it changes. */
  @Test
  void sketchDiagramFollowsTheNameOfTheTarget() {
    Diagram_LIMO sketch = model.createDiagram(model.root(), SKETCH_KIND, "Mask",
      "sketchdiagram {\n  box (b1b1b1b1) at(10, 10) size(50, 30)\n  link (c1c1c1c1) at(200, 60) <<classdiagram>> \"classman://#"
        + overview.id() + ",Overview\"\n}");
    StandaloneSketchHost sketchHost = new StandaloneSketchHost(model, sketch, translationOf(SKETCH_KIND));
    AtomicInteger redraws = new AtomicInteger();
    sketchHost.whenSourceChanged(redraws::incrementAndGet);

    overview.name.set("Accounts");

    assertEquals(1, redraws.get());
    assertTrue(sketchHost.source().contains("classman://#" + overview.id() + ",Accounts"), sketchHost.source());
  }

  private StereotypeTranslation translationOf(String kind) {
    DiagramKinds kinds = new DiagramKinds(new StandaloneClassmanServices(new ProfileStereotypes(model)));
    return new StereotypeTranslation(new ProfileStereotypes(model), switch (kind) {
      case SEQUENCE_KIND -> kinds.sequenceDiagram.stereotypeReferences();
      default -> kinds.sketchDiagram.stereotypeReferences();
    });
  }
}
