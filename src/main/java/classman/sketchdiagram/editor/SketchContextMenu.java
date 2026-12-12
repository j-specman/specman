package classman.sketchdiagram.editor;

import classman.common.editor.EditorTexts;
import classman.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.sketchdiagram.model.v001.VerticalAlign_V001;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import javax.swing.KeyStroke;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The menu of the selected elements. Shapes have their style (with bold and italic) and the alignment of their text,
 * lines their style (colors, arrowheads, width, pattern). What the elements have in common is shown as set, and a choice
 * is made for all of them. */
class SketchContextMenu extends JPopupMenu {
    private final EditorTexts texts;
    private final Runnable showDiagram;

    /** @param shapeStylePicker asks the user for the style and the font look of the shapes, and gives null if the user
     * cancels
     * @param lineStylePicker asks the user for the style and the look of the lines, and gives null if the user cancels
     * @param showDiagram shows the diagram as the editing has it now */
    SketchContextMenu(SketchDiagramEditing editing, EditorTexts texts, Supplier<SketchStyleChoice> shapeStylePicker,
                      Supplier<SketchLineChoice> lineStylePicker, Runnable showDiagram) {
        this.texts = texts;
        this.showDiagram = showDiagram;
        boolean hasShapes = !editing.formattingOfSelection().isEmpty();
        boolean hasLines = !editing.lineFormattingOfSelection().isEmpty();
        if (hasShapes) {
            addShapeItems(editing, shapeStylePicker);
        }
        if (hasShapes && hasLines) {
            addSeparator();
        }
        if (hasLines) {
            add(styleItem(hasShapes ? "menu.sketch.linestyle" : "menu.style", lineStylePicker,
                chosen -> editing.changeLineFormat(lines -> lines.apply(chosen))));
        }
        addSeparator();
        addArrangementItems(editing);
    }

    private void addArrangementItems(SketchDiagramEditing editing) {
        add(action("menu.sketch.group", SketchShortcuts.GROUP, editing.canGroup(), editing::groupSelected));
        add(action("menu.sketch.ungroup", SketchShortcuts.UNGROUP, editing.canUngroup(), editing::ungroupSelected));
        addSeparator();
        add(action("menu.sketch.tofront", SketchShortcuts.TO_FRONT, true, editing::selectedToFront));
        add(action("menu.sketch.toback", SketchShortcuts.TO_BACK, true, editing::selectedToBack));
    }

    private JMenuItem action(String textKey, KeyStroke shortcut, boolean isEnabled, Runnable operation) {
        JMenuItem item = new JMenuItem(texts.get(textKey));
        item.setAccelerator(shortcut);
        item.setEnabled(isEnabled);
        item.addActionListener(e -> {
            operation.run();
            showDiagram.run();
        });
        return item;
    }

    private void addShapeItems(SketchDiagramEditing editing, Supplier<SketchStyleChoice> stylePicker) {
        ShapeFormatting formatting = editing.formattingOfSelection();
        add(styleItem("menu.style", stylePicker, chosen -> editing.changeFormat(shapes -> shapes.apply(chosen))));
        addSeparator();
        add(choice("menu.sketch.align.horizontal", HorizontalAlign_V001.values(), formatting.commonHorizontal(),
            horizontal -> editing.changeFormat(shapes -> shapes.setHorizontal(horizontal))));
        add(choice("menu.sketch.align.vertical", VerticalAlign_V001.values(), formatting.commonVertical(),
            vertical -> editing.changeFormat(shapes -> shapes.setVertical(vertical))));
    }

    /** An entry which asks the user for a choice and applies it unless the user cancels. */
    private <C> JMenuItem styleItem(String textKey, Supplier<C> picker, Consumer<C> apply) {
        JMenuItem item = new JMenuItem(texts.get(textKey));
        item.addActionListener(e -> {
            C chosen = picker.get();
            if (chosen != null) {
                apply.accept(chosen);
                showDiagram.run();
            }
        });
        return item;
    }

    /** A submenu with one radio item for each value, the current one marked, none if the shapes differ. */
    private <T extends Enum<T>> JMenu choice(String titleKey, T[] values, T current, Consumer<T> chosen) {
        JMenu menu = new JMenu(texts.get(titleKey));
        ButtonGroup group = new ButtonGroup();
        for (T value : values) {
            JRadioButtonMenuItem item = new JRadioButtonMenuItem(
                texts.get("menu.sketch.align." + value.name().toLowerCase(Locale.ROOT)), value == current);
            item.addActionListener(e -> {
                chosen.accept(value);
                showDiagram.run();
            });
            group.add(item);
            menu.add(item);
        }
        return menu;
    }
}
