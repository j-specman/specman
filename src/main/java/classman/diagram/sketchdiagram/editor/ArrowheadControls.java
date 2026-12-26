package classman.diagram.sketchdiagram.editor;

import classman.diagram.common.editor.EditorTexts;
import classman.diagram.sketchdiagram.model.v001.ArrowSize_V001;
import classman.diagram.sketchdiagram.model.v001.Arrowhead_V001;
import com.jgoodies.forms.factories.CC;
import com.jgoodies.forms.layout.FormLayout;

import javax.swing.DefaultListCellRenderer;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import java.util.function.Consumer;

/** The controls for one end of a line in its style dialog: the kind of the arrowhead, each shown with a picture of it,
 * and its size. The size is of no use without an arrowhead, so it can only be chosen with one. */
final class ArrowheadControls {
    private final JComboBox<Arrowhead_V001> kindBox;
    private final JComboBox<ArrowSize_V001> sizeBox;
    private final JPanel panel;

    /** @param onKind told which kind the user chose
     * @param onSize told which size the user chose
     * @param onChange told after each choice, to show the look anew */
    ArrowheadControls(EditorTexts texts, Arrowhead_V001 kind, ArrowSize_V001 size, boolean isAtStart,
                      Consumer<Arrowhead_V001> onKind, Consumer<ArrowSize_V001> onSize, Runnable onChange) {
        this.kindBox = kindBox(texts, kind, isAtStart);
        this.sizeBox = sizeBox(texts, size);
        sizeBox.setEnabled(kind != Arrowhead_V001.NONE);
        kindBox.addActionListener(e -> {
            Arrowhead_V001 chosen = (Arrowhead_V001) kindBox.getSelectedItem();
            sizeBox.setEnabled(chosen != Arrowhead_V001.NONE);
            onKind.accept(chosen);
            onChange.run();
        });
        sizeBox.addActionListener(e -> {
            onSize.accept((ArrowSize_V001) sizeBox.getSelectedItem());
            onChange.run();
        });
        FormLayout layout = new FormLayout("fill:pref, 6px, fill:pref:grow", "fill:pref");
        this.panel = new JPanel(layout);
        panel.add(kindBox, CC.xy(1, 1));
        panel.add(sizeBox, CC.xy(3, 1));
    }

    JPanel panel() {
        return panel;
    }

    /** @return true if there is no arrowhead, which is the standard; a size is only chosen with an arrowhead */
    boolean isStandard() {
        return kindBox.getSelectedItem() == Arrowhead_V001.NONE;
    }

    /** Shows no arrowhead and the standard size. */
    void showStandard() {
        sizeBox.setSelectedItem(ArrowSize_V001.MEDIUM);
        kindBox.setSelectedItem(Arrowhead_V001.NONE);
    }

    /** A choice of the four arrowheads, each shown with a picture of it; the name is the tooltip. */
    private static JComboBox<Arrowhead_V001> kindBox(EditorTexts texts, Arrowhead_V001 shown, boolean isAtStart) {
        JComboBox<Arrowhead_V001> box = new JComboBox<>(Arrowhead_V001.values());
        box.setSelectedItem(shown);
        DefaultListCellRenderer base = new DefaultListCellRenderer();
        box.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = (JLabel) base.getListCellRendererComponent(list, value, index, selected, focus);
            label.setText(null);
            label.setToolTipText(texts.get("style.dialog.arrowhead." + value.keyword()));
            label.setIcon(new ArrowheadIcon(value, isAtStart));
            return label;
        });
        return box;
    }

    /** A choice of the three sizes, shown by their names. */
    private static JComboBox<ArrowSize_V001> sizeBox(EditorTexts texts, ArrowSize_V001 shown) {
        JComboBox<ArrowSize_V001> box = new JComboBox<>(ArrowSize_V001.values());
        box.setSelectedItem(shown);
        DefaultListCellRenderer base = new DefaultListCellRenderer();
        box.setRenderer((list, value, index, selected, focus) -> {
            JLabel label = (JLabel) base.getListCellRendererComponent(list, value, index, selected, focus);
            label.setText(texts.get("style.dialog.arrowsize." + value.keyword()));
            return label;
        });
        return box;
    }
}
