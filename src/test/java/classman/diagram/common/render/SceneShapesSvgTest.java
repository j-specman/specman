package classman.diagram.common.render;

import org.junit.jupiter.api.Test;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

class SceneShapesSvgTest {
  private final SceneSvgWriter writer = new SceneSvgWriter();

  private String svgOf(AbstractSceneElement element) {
    return writer.write(new Scene(List.of(element), 0, 0, 100, 50));
  }

  /** An ellipse is written by its center and its two radii. */
  @Test
  void ellipseByCenterAndRadii() {
    String svg = svgOf(new SceneEllipse(10, 20, 80, 40, "#ffff00", "#000000", 1));
    assertTrue(svg.contains("<ellipse cx=\"50\" cy=\"40\" rx=\"40\" ry=\"20\" fill=\"#ffff00\" stroke=\"#000000\"/>"), svg);
  }

  /** The corner radius of a rectangle is written as rx and ry, a sharp rectangle says nothing about it. */
  @Test
  void roundedRectangleSaysRadius() {
    String rounded = svgOf(new SceneRectangle(1, 2, 30, 40, null, "#000000").withCornerRadius(6));
    String sharp = svgOf(new SceneRectangle(1, 2, 30, 40, null, "#000000"));
    assertTrue(rounded.contains("height=\"40\" rx=\"6\" ry=\"6\" fill=\"none\""), rounded);
    assertFalse(sharp.contains("rx="), sharp);
  }

  /** The dashes of a dashed line are the same as before the dotted pattern was there. */
  @Test
  void dashedPatternUnchanged() {
    String svg = svgOf(new SceneLine(0, 0, 10, 0, true));
    assertTrue(svg.contains("stroke-dasharray=\"5,4\""), svg);
  }

  /** A dotted line has dots as long as it is wide, and gaps of twice that. */
  @Test
  void dotsAsLongAsLineIsWide() {
    String thin = svgOf(new SceneLine(0, 0, 10, 0, LinePattern.DOTTED, "#000000", 1));
    String thick = svgOf(new SceneLine(0, 0, 10, 0, LinePattern.DOTTED, "#000000", 4));
    assertTrue(thin.contains("stroke-dasharray=\"1.5,3\""), thin);
    assertTrue(thick.contains("stroke-dasharray=\"4,8\""), thick);
  }

  /** Every shape with an outline can have it dotted, or dashed. */
  @Test
  void patternAtAllOutlines() {
    double[] xs = {0, 10, 10};
    double[] ys = {0, 0, 10};
    assertTrue(svgOf(new SceneRectangle(0, 0, 9, 9, null, "#000000").withPattern(LinePattern.DASHED))
      .contains("stroke-dasharray=\"5,4\""));
    assertTrue(svgOf(new SceneEllipse(0, 0, 9, 9, null, "#000000", 1).withPattern(LinePattern.DOTTED))
      .contains("stroke-dasharray=\"1.5,3\""));
    assertTrue(svgOf(new ScenePolygon(xs, ys, null, "#000000").withPattern(LinePattern.DOTTED))
      .contains("stroke-dasharray=\"1.5,3\""));
    assertTrue(svgOf(new ScenePolyline(xs, ys, LinePattern.DOTTED, "#000000", 1))
      .contains("stroke-dasharray=\"1.5,3\""));
  }

  /** Moving an element keeps its radius and its pattern. */
  @Test
  void translatedKeepsLook() {
    SceneRectangle rectangle = new SceneRectangle(0, 0, 9, 9, null, "#000000")
      .withCornerRadius(3).withPattern(LinePattern.DOTTED).translated(5, 5);
    assertEquals(3, rectangle.cornerRadius);
    assertEquals(LinePattern.DOTTED, rectangle.pattern);
    assertEquals(LinePattern.DOTTED, new SceneEllipse(0, 0, 9, 9, null, "#000000", 1)
      .withPattern(LinePattern.DOTTED).translated(5, 5).pattern);
  }
}
