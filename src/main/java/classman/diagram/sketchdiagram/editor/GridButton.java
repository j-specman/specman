package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.DropdownArrowButton;
import classman.diagram.common.editor.EditorTexts;

import javax.swing.ButtonGroup;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.SwingUtilities;
import java.util.ArrayList;
import java.util.List;
import java.util.SortedSet;
import java.util.TreeSet;
import java.util.function.Consumer;

/** The button of the palette for the grid: a press shows or hides the dots, the small arrow opens a menu with the widths
 * of the grid, the one of the diagram checked, the widths which the user typed last, a row in which another width is typed,
 * and a choice to have no grid. */
class GridButton extends DropdownArrowButton {
    private static final List<Integer> WIDTHS = List.of(4, 8, 16);
    private static final int REMEMBERED_CUSTOM_WIDTHS = 3;
    /** The widths other than the ones of the menu which the user chose last, the latest first, as long as the application
     * runs. */
    private static final List<Integer> CUSTOM_WIDTHS = new ArrayList<>();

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

    /** Lets the menu forget the widths which were typed, as after a restart of the application. */
    static void forgetCustomWidths() {
        CUSTOM_WIDTHS.clear();
    }

    /** @return the widths which the menu offers, the smallest first: the fixed ones, the ones typed last, and the one of
     * the diagram */
    SortedSet<Integer> offeredWidths() {
        TreeSet<Integer> widths = new TreeSet<>(WIDTHS);
        widths.addAll(CUSTOM_WIDTHS);
        if (width != null) {
            widths.add(width);
        }
        return widths;
    }

    /** Takes the width which the user chose: one which is not a fixed one is remembered, so that the menu keeps offering
     * it when another width is chosen.
     * @param chosen null for no grid */
    void choose(Integer chosen) {
        if (chosen != null && !WIDTHS.contains(chosen)) {
            CUSTOM_WIDTHS.remove(chosen);
            CUSTOM_WIDTHS.add(0, chosen);
            while (CUSTOM_WIDTHS.size() > REMEMBERED_CUSTOM_WIDTHS) {
                CUSTOM_WIDTHS.remove(CUSTOM_WIDTHS.size() - 1);
            }
        }
        widthChosen.accept(chosen);
    }

    @Override
    protected List<String> possibleTexts() {
        return List.of(texts.get("palette.label.grid"));
    }

    @Override
    protected void openMenu() {
        JPopupMenu menu = new JPopupMenu();
        ButtonGroup group = new ButtonGroup();
        for (Integer offered : offeredWidths()) {
            addItem(menu, group, String.valueOf(offered), offered.equals(width), offered);
        }
        menu.addSeparator();
        GridWidthRow row = new GridWidthRow(texts, width == null ? SketchDiagramEditing.DEFAULT_GRID : width, entered -> {
            menu.setVisible(false);
            choose(entered);
        });
        menu.add(row);
        menu.addSeparator();
        addItem(menu, group, texts.get("menu.grid.none"), width == null, null);
        menu.setFocusable(true);
        menu.show(this, getWidth(), 0);
        SwingUtilities.invokeLater(row::focusField);
    }

    private void addItem(JPopupMenu menu, ButtonGroup group, String text, boolean isChecked, Integer chosenWidth) {
        JRadioButtonMenuItem item = new JRadioButtonMenuItem(text, isChecked);
        item.addActionListener(e -> choose(chosenWidth));
        group.add(item);
        menu.add(item);
    }
}
