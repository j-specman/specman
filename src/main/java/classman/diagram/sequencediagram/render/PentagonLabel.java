package classman.diagram.sequencediagram.render;

import classman.diagram.common.render.StereotypeLook;
import classman.diagram.common.render.StereotypeRow;
import classman.diagram.common.render.TextMeasurer;
import classman.diagram.common.render.VectorImage;
import classman.diagram.sequencediagram.model.v001.FragmentModel_V001;

import static classman.diagram.common.render.DiagramStyle.STEREOTYPE_ICON_GAP;

/**
 * What stands in the pentagon of a fragment, from left to right: the stereotype row and the text of the fragment, then
 * the icon of the stereotype. Without a stereotype the word of the operator and the text stand in one piece; a
 * stereotype replaces the word of the operator. All offsets are from the start of the content, which is right of the
 * padding of the pentagon.
 */
final class PentagonLabel {
    /** The stereotype row with its angle brackets, null if there is nothing to show. */
    final String stereotypeRow;
    final double stereotypeWidth;
    /** The word of the operator and the text in one piece, or just the text behind a stereotype, null if there is none. */
    final String name;
    final double nameOffset;
    final double nameWidth;
    /** Where the free text of the fragment stands, which is right of the word of the operator, if there is one. */
    final double textOffset;
    final double textWidth;
    /** Null if there is none. */
    final VectorImage icon;
    final double iconOffset;
    final double iconSize;
    /** The width of the content, at least as wide as a stereotype without anything to show needs to stay visible. */
    final double width;

    private PentagonLabel(String stereotypeRow, double stereotypeWidth, String name, double nameOffset, double nameWidth,
                          double textOffset, double textWidth, VectorImage icon, double iconOffset, double iconSize,
                          double width) {
        this.stereotypeRow = stereotypeRow;
        this.stereotypeWidth = stereotypeWidth;
        this.name = name;
        this.nameOffset = nameOffset;
        this.nameWidth = nameWidth;
        this.textOffset = textOffset;
        this.textWidth = textWidth;
        this.icon = icon;
        this.iconOffset = iconOffset;
        this.iconSize = iconSize;
        this.width = width;
    }

    /** @param look what the host knows about the stereotype of the fragment, null if there is none or it isn't known */
    static PentagonLabel of(FragmentModel_V001 fragment, StereotypeLook look, TextMeasurer measurer) {
        String freeText = fragment.text == null ? null : fragment.text.replace('\n', ' ');
        double textWidth = freeText == null ? 0 : measurer.width(freeText, true);
        if (fragment.stereotype == null) {
            String prefix = fragment.operator.labelPrefix(fragment.text);
            String name = freeText == null ? fragment.operator.keyword : prefix + freeText;
            return new PentagonLabel(null, 0, name, 0, measurer.width(name, true), measurer.width(prefix, true),
                textWidth, null, 0, 0, measurer.width(name, true));
        }
        String row = StereotypeRow.text(fragment.stereotype, look);
        VectorImage icon = StereotypeRow.iconOf(fragment.stereotype, look);
        double rowWidth = row == null ? 0 : measurer.width(row, false);
        double textOffset = row == null ? 0 : rowWidth + measurer.width(" ", false);
        double end = freeText != null ? textOffset + textWidth : rowWidth;
        double iconSize = measurer.lineHeight();
        double iconOffset = icon == null ? 0 : end + (end > 0 ? STEREOTYPE_ICON_GAP : 0);
        double width = icon == null ? end : iconOffset + iconSize;
        return new PentagonLabel(row, rowWidth, freeText, textOffset, textWidth, textOffset, textWidth, icon, iconOffset,
            icon == null ? 0 : iconSize, Math.max(width, iconSize));
    }
}
