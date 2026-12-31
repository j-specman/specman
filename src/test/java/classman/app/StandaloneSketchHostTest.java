package classman.app;

import classman.diagram.common.profile.ProfileStereotypes;
import classman.diagram.common.profile.StereotypeTranslation;
import classman.diagram.sketchdiagram.model.v001.change.SketchStereotypeReferences_V001;
import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import classman.model.live.Stereotype_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static classman.diagram.kind.SketchDiagramKind.SKETCH_KIND;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The editor of a sketch diagram in the stand-alone application works on the model: what it does is part of the one
 * history of the model, and the source goes there and back as it is, apart from the icons of the profile, which the file
 * names by ID and the editor by name. */
class StandaloneSketchHostTest {
  private static final String FILE = "sketchdiagram \"Idea\" (bbbbbbbb) {\n}\n";
  private static final String EDITED = "sketchdiagram \"Idea\" (bbbbbbbb) {\n    box (11111111) at 10, 10 size 80, 40\n}\n";
  private static final String WITH_ICON = """
      sketchdiagram "Idea" (bbbbbbbb) {
          icon (11111111) at(5, 6) size(24, 24) "Old" (7b2f90c1)
          icon (22222222) at(40, 6) size(24, 24) "Free"
      }
      """;

  private ClassmanModel_LIMO model;
  private Diagram_LIMO diagram;
  private StandaloneSketchHost host;
  private final AtomicInteger refreshes = new AtomicInteger();
  private final AtomicInteger redraws = new AtomicInteger();

  @BeforeEach
  void setUp() {
    model = new ClassmanModel_LIMO("Ideas", new Random(3));
    model.createStereotype("7b2f90c1", "Save");
    diagram = model.createDiagram(model.root(), "bbbbbbbb", SKETCH_KIND, "Idea", FILE);
    host = new StandaloneSketchHost(model, diagram,
      new StereotypeTranslation(new ProfileStereotypes(model), new SketchStereotypeReferences_V001()));
    host.whenSourceChanged(refreshes::incrementAndGet);
    host.whenLookChanged(redraws::incrementAndGet);
  }

  /** The editor gets the source of the file as it is, and what it reports is stored as it is. */
  @Test
  void sourceGoesThereAndBackAsItIs() {
    assertEquals(FILE, host.source());

    host.sourceChanged(EDITED);

    assertEquals(EDITED, diagram.source.get());
    assertEquals(EDITED, host.source());
  }

  /** Undo is the one of the model: it takes back the last step and the editor is told. */
  @Test
  void undoIsTheModelsUndo() {
    host.sourceChanged(EDITED);
    refreshes.set(0);

    host.undo();

    assertEquals(FILE, diagram.source.get());
    assertEquals(1, refreshes.get());
  }

  /** The editor gets the icon of a stereotype of the profile with the name which it has now, without the ID. */
  @Test
  void iconShowsCurrentNameOfItsStereotype() {
    diagram.source.set(WITH_ICON);

    String source = host.source();

    assertTrue(source.contains("\"Save\""), source);
    assertFalse(source.contains("7b2f90c1"), source);
    assertTrue(source.contains("\"Free\""), source);
    assertEquals(WITH_ICON, diagram.source.get());
  }

  /** An icon which the editor names after a stereotype is stored with the ID of the stereotype, one which no stereotype
   * has the name of stays a name. */
  @Test
  void iconIsStoredByIdOfItsStereotype() {
    host.sourceChanged(WITH_ICON.replace("\"Old\" (7b2f90c1)", "\"Save\""));

    assertTrue(diagram.source.get().contains("\"Save\" (7b2f90c1)"), diagram.source.get());
    assertTrue(diagram.source.get().contains("\"Free\"\n"), diagram.source.get());
  }

  /** The stereotype is renamed: the editor draws the diagram anew with the new name, the file stays as it is. */
  @Test
  void renamedStereotypeShowsOnItsIcon() {
    diagram.source.set(WITH_ICON);

    model.find("7b2f90c1", Stereotype_LIMO.class).name.set("Store");

    assertTrue(host.source().contains("\"Store\""), host.source());
    assertEquals(WITH_ICON, diagram.source.get());
    assertEquals(1, redraws.get());
  }

  /** The stereotype is deleted: the icon stays with the name which the file has, the ID which leads nowhere is not given to
   * the editor, since only a name can bring the icon back. */
  @Test
  void iconOfDeletedStereotypeKeepsItsNameButNotTheId() {
    diagram.source.set(WITH_ICON);
    model.removeStereotype(model.find("7b2f90c1", Stereotype_LIMO.class));

    String source = host.source();

    assertTrue(source.contains("\"Old\""), source);
    assertFalse(source.contains("7b2f90c1"), source);
  }

  /** A stereotype which is created again under the name of the icon gets the icon back, with its new ID. */
  @Test
  void stereotypeCreatedAgainTakesTheIconBack() {
    diagram.source.set(WITH_ICON);
    model.removeStereotype(model.find("7b2f90c1", Stereotype_LIMO.class));
    model.createStereotype("7b2f90d9", "Old");

    host.sourceChanged(host.source());

    assertTrue(diagram.source.get().contains("\"Old\" (7b2f90d9)"), diagram.source.get());
  }

  /** The editor shows the stereotype of an icon in the model by its name: the host passes its ID on, and knows only the
   * names which the profile has. */
  @Test
  void stereotypeOfIconIsShownInModelByName() {
    List<String> shown = new ArrayList<>();
    host.whenShowingInModel(shown::add);

    assertTrue(host.canShowConfigInModel("Save"));
    assertFalse(host.canShowConfigInModel("Ghost"));
    host.showConfigInModel("Save");
    host.showConfigInModel("Ghost");

    assertEquals(List.of("7b2f90c1"), shown);
  }
}
