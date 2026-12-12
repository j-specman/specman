package classman.sketchdiagram.editor;

import classman.common.editor.Can;
import classman.common.editor.EditorTexts;
import classman.common.editor.StyleMenuEntry;
import classman.common.model.v001.ElementStyleModel_V001;
import classman.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.sketchdiagram.model.v001.VerticalAlign_V001;

import javax.swing.ButtonGroup;
import javax.swing.JCheckBoxMenuItem;
import javax.swing.JMenu;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;

/** The menu of the selected shapes: style, bold, italic and the alignment of the text. What the shapes have in common is
 * shown as set, and a choice is made for all of them. */
class ShapeContextMenu extends JPopupMenu {
    private final EditorTexts texts;
    private final Runnable showDiagram;

    /** @param stylePicker asks the user for a style, given a copy of the one to start from, and gives null if the user
     * does not choose one
     * @param showDiagram shows the diagram as the editing has it now */
    ShapeContextMenu(SketchDiagramEditing editing, EditorTexts texts, UnaryOperator<ElementStyleModel_V001> stylePicker,
                     Runnable showDiagram) {
        this.texts = texts;
        this.showDiagram = showDiagram;
        ShapeFormatting formatting = editing.formattingOfSelection();
        add(new StyleMenuEntry(texts, formatting.first().style, Can.YES, stylePicker,
            chosen -> editing.changeFormat(shapes -> shapes.setStyle(chosen)), showDiagram));
        addSeparator();
        add(checkItem("menu.sketch.bold", formatting.allBold(),
            bold -> editing.changeFormat(shapes -> shapes.setBold(bold))));
        add(checkItem("menu.sketch.italic", formatting.allItalic(),
            italic -> editing.changeFormat(shapes -> shapes.setItalic(italic))));
        addSeparator();
        add(choice("menu.sketch.align.horizontal", HorizontalAlign_V001.values(), formatting.commonHorizontal(),
            horizontal -> editing.changeFormat(shapes -> shapes.setHorizontal(horizontal))));
        add(choice("menu.sketch.align.vertical", VerticalAlign_V001.values(), formatting.commonVertical(),
            vertical -> editing.changeFormat(shapes -> shapes.setVertical(vertical))));
    }

    private JCheckBoxMenuItem checkItem(String key, boolean isChecked, Consumer<Boolean> changed) {
        JCheckBoxMenuItem item = new JCheckBoxMenuItem(texts.get(key), isChecked);
        item.addActionListener(e -> {
            changed.accept(item.isSelected());
            showDiagram.run();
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
