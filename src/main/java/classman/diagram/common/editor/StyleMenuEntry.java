package classman.diagram.common.editor;

import classman.model.v001.shared.ElementStyleModel_V001;

import javax.swing.JMenuItem;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** The menu entry which opens the style dialog of an element and gives the element the style which the user has
 * chosen. It can't be chosen while the element can't get a style, and its tooltip says why. */
public class StyleMenuEntry extends JMenuItem {

  /** @param current the style which the element has now, which the dialog starts from as a copy
   * @param can whether the element can get a style right now
   * @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
   * doesn't choose one
   * @param setStyle gives the element the style which the user has chosen, as the editing does it
   * @param showDiagram shows the diagram as the editing has it now */
  public StyleMenuEntry(EditorTexts texts, ElementStyleModel_V001 current, Can can,
                        UnaryOperator<ElementStyleModel_V001> stylePicker,
                        Consumer<ElementStyleModel_V001> setStyle, Runnable showDiagram) {
    super(texts.get("menu.style"));
    can.applyTo(this);
    addActionListener(e -> {
      ElementStyleModel_V001 chosen = stylePicker.apply(current.copy());
      if (chosen != null) {
        setStyle.accept(chosen);
        showDiagram.run();
      }
    });
  }
}
