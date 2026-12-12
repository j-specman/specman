package classman.sketchdiagram.editor;

import classman.common.editor.EditorTexts;
import classman.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.sketchdiagram.model.v001.VerticalAlign_V001;

import javax.swing.ButtonGroup;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;
import javax.swing.JRadioButtonMenuItem;
import java.util.Locale;
import java.util.function.Consumer;
import java.util.function.Supplier;

/** The menu of the selected shapes: style, bold, italic and the alignment of the text. What the shapes have in common is
 * shown as set, and a choice is made for all of them. */
class ShapeContextMenu extends JPopupMenu {
    private final EditorTexts texts;
    private final Runnable showDiagram;

    /** @param stylePicker asks the user for the style and the font look of the shapes, and gives null if the user cancels
     * @param showDiagram shows the diagram as the editing has it now */
    ShapeContextMenu(SketchDiagramEditing editing, EditorTexts texts, Supplier<SketchStyleChoice> stylePicker,
                     Runnable showDiagram) {
        this.texts = texts;
        this.showDiagram = showDiagram;
        ShapeFormatting formatting = editing.formattingOfSelection();
        JMenuItem styleItem = new JMenuItem(texts.get("menu.style"));
        styleItem.addActionListener(e -> {
            SketchStyleChoice chosen = stylePicker.get();
            if (chosen != null) {
                editing.changeFormat(shapes -> shapes.apply(chosen));
                showDiagram.run();
            }
        });
        add(styleItem);
        addSeparator();
        add(choice("menu.sketch.align.horizontal", HorizontalAlign_V001.values(), formatting.commonHorizontal(),
            horizontal -> editing.changeFormat(shapes -> shapes.setHorizontal(horizontal))));
        add(choice("menu.sketch.align.vertical", VerticalAlign_V001.values(), formatting.commonVertical(),
            vertical -> editing.changeFormat(shapes -> shapes.setVertical(vertical))));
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
