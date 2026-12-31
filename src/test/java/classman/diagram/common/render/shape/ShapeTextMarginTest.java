package classman.diagram.common.render.shape;

import classman.diagram.common.model.v001.shape.BoxModel_V001;
import classman.diagram.common.render.AwtTextMeasurer;
import classman.diagram.common.render.ChangeColors;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** The text of a box keeps away from its rounded corners. */
class ShapeTextMarginTest {
  static {
    System.setProperty("java.awt.headless", "true");
  }

  private final ShapeLayouter layouter = new ShapeLayouter(new AwtTextMeasurer(), ChangeColors.NONE);

  private ShapeLayout layoutWithRadius(int radius, int width) {
    BoxModel_V001 box = new BoxModel_V001(0, 0, width);
    box.height = 100;
    box.radius = radius;
    box.text = "Billing";
    return layouter.layout(box);
  }

  /** The margin at both sides grows by the radius. */
  @Test
  void marginGrowsWithRadius() {
    ShapeLayout sharp = layoutWithRadius(0, 300);
    ShapeLayout round = layoutWithRadius(20, 300);

    assertEquals(sharp.textArea.x + 20, round.textArea.x, 0.001);
    assertEquals(sharp.textArea.width - 40, round.textArea.width, 0.001);
  }

  /** A radius which is large for a narrow box doesn't squeeze the text area away. */
  @Test
  void textAreaKeepsHalfOfTheWidth() {
    ShapeLayout narrow = layoutWithRadius(80, 100);

    assertTrue(narrow.textArea.width >= 50 - 0.001, "width " + narrow.textArea.width);
  }
}
