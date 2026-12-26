package classman.diagram.sketchdiagram.editor;

import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractOutlinedShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.AbstractShapeModel_V001;
import classman.diagram.sketchdiagram.model.v001.HorizontalAlign_V001;
import classman.diagram.sketchdiagram.model.v001.TextAlignModel_V001;
import classman.diagram.sketchdiagram.model.v001.VerticalAlign_V001;
import classman.diagram.sketchdiagram.render.SketchShapeLayouter;

import java.util.EnumSet;
import java.util.List;
import java.util.Set;

/** The look of the text and of the colors of the selected shapes: what they have in common, which the menu shows, and
 * changing it for all of them. Each change tells whether it changed anything. */
final class ShapeFormatting {
    private final List<AbstractShapeModel_V001> shapes;

    ShapeFormatting(List<AbstractShapeModel_V001> shapes) {
        this.shapes = shapes;
    }

    boolean isEmpty() {
        return shapes.isEmpty();
    }

    AbstractShapeModel_V001 first() {
        return shapes.get(0);
    }

    /** @return the first of the shapes which have an outline, a box or an ellipse, null if there is none */
    AbstractOutlinedShapeModel_V001 firstOutlined() {
        return shapes.stream().filter(shape -> shape instanceof AbstractOutlinedShapeModel_V001)
            .map(shape -> (AbstractOutlinedShapeModel_V001) shape).findFirst().orElse(null);
    }

    boolean allBold() {
        return shapes.stream().allMatch(shape -> shape.bold);
    }

    boolean allItalic() {
        return shapes.stream().allMatch(shape -> shape.italic);
    }

    /** @return the alignment which all shapes have, null if they differ */
    HorizontalAlign_V001 commonHorizontal() {
        HorizontalAlign_V001 common = SketchShapeLayouter.alignOf(first()).horizontal;
        return shapes.stream().allMatch(shape -> SketchShapeLayouter.alignOf(shape).horizontal == common) ? common : null;
    }

    VerticalAlign_V001 commonVertical() {
        VerticalAlign_V001 common = SketchShapeLayouter.alignOf(first()).vertical;
        return shapes.stream().allMatch(shape -> SketchShapeLayouter.alignOf(shape).vertical == common) ? common : null;
    }

    /** @return the parts of the style which every shape has, which is what the style dialog can change for all */
    Set<StyleProperty_V001> commonStyleProperties() {
        Set<StyleProperty_V001> common = EnumSet.allOf(StyleProperty_V001.class);
        for (AbstractShapeModel_V001 shape : shapes) {
            common.retainAll(shape.styleProperties());
        }
        return common;
    }

    boolean setBold(boolean bold) {
        boolean changed = false;
        for (AbstractShapeModel_V001 shape : shapes) {
            changed |= shape.bold != bold;
            shape.bold = bold;
        }
        return changed;
    }

    boolean setItalic(boolean italic) {
        boolean changed = false;
        for (AbstractShapeModel_V001 shape : shapes) {
            changed |= shape.italic != italic;
            shape.italic = italic;
        }
        return changed;
    }

    boolean setHorizontal(HorizontalAlign_V001 horizontal) {
        boolean changed = false;
        for (AbstractShapeModel_V001 shape : shapes) {
            changed |= assignAlign(shape, new TextAlignModel_V001(horizontal, SketchShapeLayouter.alignOf(shape).vertical));
        }
        return changed;
    }

    boolean setVertical(VerticalAlign_V001 vertical) {
        boolean changed = false;
        for (AbstractShapeModel_V001 shape : shapes) {
            changed |= assignAlign(shape, new TextAlignModel_V001(SketchShapeLayouter.alignOf(shape).horizontal, vertical));
        }
        return changed;
    }

    /** Gives each shape what the user chose in the style dialog: the parts of the style which it has, bold and italic
     * where the user touched them, and the width and the pattern of the outline of those which have one. */
    boolean apply(SketchStyleChoice choice) {
        boolean changed = setStyle(choice.style);
        for (AbstractShapeModel_V001 shape : shapes) {
            if (shape instanceof AbstractOutlinedShapeModel_V001 outlined) {
                changed |= choice.outline.applyTo(outlined.outline);
            }
        }
        if (choice.bold != null) {
            changed |= setBold(choice.bold);
        }
        if (choice.italic != null) {
            changed |= setItalic(choice.italic);
        }
        return changed;
    }

    /** Gives each shape the parts of the style which it has, as far as the style has them. */
    boolean setStyle(ElementStyleModel_V001 chosen) {
        boolean changed = false;
        for (AbstractShapeModel_V001 shape : shapes) {
            ElementStyleModel_V001 next = shape.style.with(chosen, shape.styleProperties());
            changed |= !next.equals(shape.style);
            shape.style = next;
        }
        return changed;
    }

    /** Gives the shape the alignment; the one which its kind has anyway is not written to the source.
     * @return true if the shape is aligned differently now */
    static boolean assignAlign(AbstractShapeModel_V001 shape, TextAlignModel_V001 align) {
        TextAlignModel_V001 before = SketchShapeLayouter.alignOf(shape);
        shape.align = align.equals(SketchShapeLayouter.defaultAlignOf(shape)) ? null : align;
        return !before.equals(align);
    }
}
