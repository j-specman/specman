package classman.sketchdiagram.editor;

import classman.common.editor.DropdownArrowButton;
import classman.common.editor.EditorTexts;

import javax.swing.ButtonGroup;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import java.util.List;
import java.util.TreeSet;
import java.util.function.Consumer;

/** The button of the palette for the grid: a press shows or hides the dots, the small arrow opens a menu with the widths
 * of the grid, the one of the diagram checked, and a choice to have no grid. */
class GridButton extends DropdownArrowButton {
    private static final List<Integer> WIDTHS = List.of(5, 10, 20, 25);

    private final EditorTexts texts;
    private final Consumer<Integer> widthChosen;
    private Integer width;

    /** @param widthChosen is run with the width which the user chose in the menu, null for no grid */
    GridButton(EditorTexts texts, Consumer<Integer> widthChosen) {
        this.texts = texts;
        this.widthChosen = widthChosen;
    }

    /** Shows the grid of the diagram: the menu checks its width, the button is pressed while its dots are shown.
     * @param width null if the diagram has no grid */
    void showGrid(Integer width, boolean areDotsShown) {
        this.width = width;
        setSelected(width != null && areDotsShown);
    }

    @Override
    protected List<String> possibleTexts() {
        return List.of(texts.get("palette.label.grid"));
    }

    @Override
    protected void openMenu() {
        JPopupMenu menu = new JPopupMenu();
        ButtonGroup group = new ButtonGroup();
        TreeSet<Integer> widths = new TreeSet<>(WIDTHS);
        if (width != null) {
            widths.add(width);
        }
        for (Integer offered : widths) {
            addItem(menu, group, String.valueOf(offered), offered.equals(width), offered);
        }
        menu.addSeparator();
        addItem(menu, group, texts.get("menu.grid.none"), width == null, null);
        menu.show(this, getWidth(), 0);
    }

    private void addItem(JPopupMenu menu, ButtonGroup group, String text, boolean isChecked, Integer chosenWidth) {
        JRadioButtonMenuItem item = new JRadioButtonMenuItem(text, isChecked);
        item.addActionListener(e -> widthChosen.accept(chosenWidth));
        group.add(item);
        menu.add(item);
    }
}
