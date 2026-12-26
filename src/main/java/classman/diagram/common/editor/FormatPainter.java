package classman.diagram.common.editor;

import classman.diagram.common.model.v001.AbstractDiagramElementModel_V001;
import classman.model.v001.shared.ElementStyleModel_V001;
import classman.model.v001.shared.StyleProperty_V001;

import java.util.EnumSet;
import java.util.Set;

/** What the format painter has picked up: the style of an element, which it gives to other elements as far as they
 * have the same parts. A part which one of them hasn't, like the fill of a relation, is neither taken nor given. */
public final class FormatPainter {
  private ElementStyleModel_V001 style = new ElementStyleModel_V001();
  private Set<StyleProperty_V001> properties = Set.of();

  /** Takes the style of the element, which must have one. */
  public void pickUp(AbstractDiagramElementModel_V001 source) {
    pickUp(source.style, source.styleProperties());
  }

  /** Takes the style of an element which isn't an {@link AbstractDiagramElementModel_V001}, like a fragment.
   * @param sourceProperties the parts which the element has */
  public void pickUp(ElementStyleModel_V001 sourceStyle, Set<StyleProperty_V001> sourceProperties) {
    style = sourceStyle.copy();
    properties = sourceProperties;
  }

  /** @return the style which the target gets: its own, with the parts it has in common with the element which was
   * picked up replaced by those of that element, so that a standard part takes a style back, too */
  public ElementStyleModel_V001 styleFor(AbstractDiagramElementModel_V001 target) {
    return styleFor(target.style, target.styleProperties());
  }

  /** @return the style which a target gets whose own style and parts are given, see
   * {@link #styleFor(AbstractDiagramElementModel_V001)} */
  public ElementStyleModel_V001 styleFor(ElementStyleModel_V001 targetStyle, Set<StyleProperty_V001> targetProperties) {
    Set<StyleProperty_V001> common = EnumSet.noneOf(StyleProperty_V001.class);
    common.addAll(properties);
    common.retainAll(targetProperties);
    return targetStyle.with(style, common);
  }
}
