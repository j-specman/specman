package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.List;
import java.util.Random;

import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;

/** The editors of all diagram kinds track the changes of the document: the mode and the change set are those of the
 * settings of the model. */
class StandaloneChangeTrackingTest {
  private ClassmanModel_LIMO model;
  private StandaloneSketchHost host;

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Ideas", new Random(3));
    host = new StandaloneSketchHost(model,
      model.createDiagram(model.root(), "bbbbbbbb", SKETCH_KIND, "Idea", "sketchdiagram \"Idea\" (bbbbbbbb) {\n}\n"),
      new StereotypeTranslation(new ProfileStereotypes(model), new SketchStereotypeReferences_V001()));
  }

  /** Nothing is tracked until the user switches it on, and then the marks get the change set of the document. */
  @Test
  void tracksTheChangeSetOfTheDocumentOnceSwitchedOn() {
    assertNull(host.trackedChangeSet());
    assertEquals("yellow", host.currentChangeSet());

    host.trackChanges(true);
    host.chooseChangeSet("pink");

    assertEquals("pink", host.trackedChangeSet());
    host.trackChanges(false);
    assertNull(host.trackedChangeSet());
    assertEquals("pink", host.currentChangeSet());
  }

  /** The mode is not what the user did to the model, so undo doesn't take it back. */
  @Test
  void modeIsNoStepOfTheHistory() {
    model.discardHistory();

    host.trackChanges(true);
    host.chooseChangeSet("lilac");

    assertFalse(model.canUndo());
    assertEquals("lilac", model.settings().changeSetName.get());
  }

  /** The editors choose from the change sets and show the colors of the shared palette. */
  @Test
  void servicesKnowThePalette() {
    StandaloneClassmanServices services = new StandaloneClassmanServices(new ProfileStereotypes(model));

    assertEquals(List.of("yellow", "lilac", "blue", "orange", "pink"), services.changeSets());
    assertEquals("#82d2ff", services.changeColors().strongColorOf("blue"));
    assertEquals("#808080", services.changeColors().selectionColorOf("blue"));
    assertNull(services.changeColors().strongColorOf("green"));
  }
}
