package classman.app;

import classman.model.live.ClassmanModel_LIMO;
import classman.model.live.Diagram_LIMO;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.Random;
import java.util.concurrent.atomic.AtomicInteger;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The editor of a sketch diagram in the stand-alone application works on the model: what it does is part of the one
 * history of the model, and the source goes there and back as it is. */
class StandaloneSketchHostTest {
  private static final String FILE = "sketchdiagram \"Idea\" (bbbbbbbb) {\n}\n";
  private static final String EDITED = "sketchdiagram \"Idea\" (bbbbbbbb) {\n    box (11111111) at 10, 10 size 80, 40\n}\n";

  private Diagram_LIMO diagram;
  private StandaloneSketchHost host;
  private final AtomicInteger refreshes = new AtomicInteger();

  @BeforeEach
  void setUp() {
    ClassmanModel_LIMO model = new ClassmanModel_LIMO("Ideas", new Random(3));
    diagram = model.createDiagram(model.root(), "bbbbbbbb", "sketchdiagram", "Idea", FILE);
    host = new StandaloneSketchHost(model, diagram);
    host.whenSourceChanged(refreshes::incrementAndGet);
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
}
