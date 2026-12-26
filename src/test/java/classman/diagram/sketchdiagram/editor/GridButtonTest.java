package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

import static org.junit.jupiter.api.Assertions.assertEquals;

/** The widths which the menu of the grid button offers. */
class GridButtonTest {
  private final List<Integer> chosen = new ArrayList<>();
  private GridButton button;

  @BeforeEach
  void newButton() {
    GridButton.forgetCustomWidths();
    button = new GridButton(new EditorTexts(Locale.ENGLISH), chosen::add);
  }

  private List<Integer> offered() {
    return List.copyOf(button.offeredWidths());
  }

  /** Without anything typed, the menu has the fixed widths. */
  @Test
  void fixedWidthsOnly() {
    assertEquals(List.of(4, 8, 16), offered());
  }

  /** A width which was typed stays in the menu when a fixed width is chosen after it. */
  @Test
  void typedWidthStays() {
    button.choose(37);
    button.showGrid(37, true);
    button.choose(8);
    button.showGrid(8, true);

    assertEquals(List.of(4, 8, 16, 37), offered());
    assertEquals(List.of(37, 8), chosen);
  }

  /** Only the three widths typed last are kept. */
  @Test
  void lastThreeTypedWidths() {
    for (int width : new int[] {31, 32, 33, 34}) {
      button.choose(width);
    }

    assertEquals(List.of(4, 8, 16, 32, 33, 34), offered());
  }

  /** The width of the diagram is offered as long as it is the one of the diagram, without being remembered. */
  @Test
  void widthOfDiagramNotRemembered() {
    button.showGrid(6, true);
    assertEquals(List.of(4, 6, 8, 16), offered());

    button.showGrid(8, true);
    assertEquals(List.of(4, 8, 16), offered());
  }
}
