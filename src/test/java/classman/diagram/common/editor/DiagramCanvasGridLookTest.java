package classman.diagram.common.editor;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/** How far the grid points have grown into crosses. */
class DiagramCanvasGridLookTest {
  /** Points which are close stay dots, far apart ones become crosses whose arms grow up to a limit. */
  @Test
  void dotsTurnIntoCrosses() {
    assertEquals(0, DiagramCanvas.gridArmPixels(4), 0.001);
    assertEquals(0, DiagramCanvas.gridArmPixels(20), 0.001);
    assertTrue(DiagramCanvas.gridArmPixels(30) > 0);
    assertTrue(DiagramCanvas.gridArmPixels(30) < DiagramCanvas.gridArmPixels(40));
    assertEquals(6, DiagramCanvas.gridArmPixels(50), 0.001);
    assertEquals(6, DiagramCanvas.gridArmPixels(400), 0.001);
  }
}
