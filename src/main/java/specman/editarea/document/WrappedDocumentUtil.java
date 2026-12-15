package specman.editarea.document;

import specman.ChangeSet;

import javax.swing.text.AttributeSet;
import javax.swing.text.MutableAttributeSet;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.html.CSS;
import javax.swing.text.html.HTML;
import java.util.ArrayList;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;

import static specman.ChangeSet.STEPNUMBER_LINK_COLOR;
import static specman.graphics.Styles.INDIKATOR_GELOESCHT_MARKIERT;

public class WrappedDocumentUtil {

  public record DeletionRange(int start, int end) {}

  // ---- Change detection -------------------------------------------------------

  public static boolean elementHatDurchgestrichenenText(WrappedElement e) {
    AttributeSet attr = e.getAttributes();
    return StyleConstants.isStrikeThrough(attr);
  }

  public static boolean elementHatAenderungshintergrund(WrappedElement e) {
    return elementHatAenderungshintergrund(e, null);
  }

  public static boolean elementHatAenderungshintergrund(WrappedElement e, ChangeSet cs) {
    String cssColor = getBackgroundColorFromElement(e);
    if (cs != null) {
      return cs.isAnyBackground(cssColor);
    }
    return ChangeSet.isAnyChangeSetBackground(cssColor);
  }

  public static boolean stepnumberLinkNormalStyleSet(WrappedElement element) {
    String color = getBackgroundColorFromElement(element);
    return STEPNUMBER_LINK_COLOR.isBackground(color);
  }

  public static boolean stepnumberLinkChangedStyleSet(WrappedElement element) {
    return stepnumberLinkChangedStyleSet(element, null);
  }

  public static boolean stepnumberLinkChangedStyleSet(WrappedElement element, ChangeSet cs) {
    String color = getBackgroundColorFromElement(element);
    if (color == null) {
      return false;
    }
    if (cs != null) {
      return color.equalsIgnoreCase(cs.stepnumberLinkHtmlColor());
    }
    return ChangeSet.isAnyStepnumberLinkChangedBackground(color);
  }

  public static boolean stepnumberLinkStyleSet(WrappedElement element) {
    return element != null &&
      (stepnumberLinkNormalStyleSet(element) || stepnumberLinkChangedStyleSet(element));
  }

  /** @return the target of the hyperlink the element is part of, null if it isn't part of a hyperlink */
  public static String hyperlinkTarget(WrappedElement element) {
    return element == null ? null : hyperlinkTarget(element.getAttributes());
  }

  /** @return the target of the hyperlink the attributes of a character belong to, null if it isn't part of a hyperlink */
  public static String hyperlinkTarget(AttributeSet attributes) {
    Object anchor = attributes.getAttribute(HTML.Tag.A);
    if (!(anchor instanceof AttributeSet)) {
      return null;
    }
    Object target = ((AttributeSet) anchor).getAttribute(HTML.Attribute.HREF);
    return target != null ? target.toString() : null;
  }

  static String getBackgroundColorFromElement(WrappedElement element) {
    Object backgroundColorValue = element.getAttributes().getAttribute(CSS.Attribute.BACKGROUND_COLOR);
    return backgroundColorValue != null ? backgroundColorValue.toString() : null;
  }

  /**
   * Removes background-color and deletion-strikethrough attributes from {@code attrs}, including
   * inline CSS {@code style="background-color: ..."} nested inside tag attributes such as
   * {@link HTML.Tag#SPAN} (which otherwise override {@link CSS.Attribute#BACKGROUND_COLOR} when
   * Swing's {@code StyleSheet} computes view attributes for painting). Empty {@code <span>}
   * attributes left behind after stripping are removed completely.
   */
  public static void stripBackgroundAndDeletionAttributes(MutableAttributeSet attrs) {
    attrs.removeAttribute(CSS.Attribute.BACKGROUND_COLOR);
    attrs.removeAttribute(StyleConstants.Background);
    attrs.removeAttribute(StyleConstants.StrikeThrough);
    attrs.removeAttribute(HTML.Tag.STRIKE);
    attrs.removeAttribute(HTML.Tag.S);
    removeLineThroughDecoration(attrs);

    List<Object> keys = new ArrayList<>();
    for (Enumeration<?> names = attrs.getAttributeNames(); names.hasMoreElements(); ) {
      keys.add(names.nextElement());
    }
    for (Object key : keys) {
      if (key == AttributeSet.ResolveAttribute) {
        continue;
      }
      Object value = attrs.getAttribute(key);
      if (value instanceof AttributeSet nested) {
        SimpleAttributeSet cleanedNested = new SimpleAttributeSet(nested);
        cleanedNested.removeAttribute(CSS.Attribute.BACKGROUND_COLOR);
        cleanedNested.removeAttribute(StyleConstants.Background);
        cleanedNested.removeAttribute(StyleConstants.StrikeThrough);
        removeLineThroughDecoration(cleanedNested);
        Object styleObj = cleanedNested.getAttribute(HTML.Attribute.STYLE);
        if (styleObj != null) {
          String cleanedStyle = stripBackgroundAndLineThroughFromCss(styleObj.toString());
          if (cleanedStyle.isEmpty()) {
            cleanedNested.removeAttribute(HTML.Attribute.STYLE);
          }
          else {
            cleanedNested.addAttribute(HTML.Attribute.STYLE, cleanedStyle);
          }
        }
        if (key == HTML.Tag.SPAN && cleanedNested.getAttributeCount() == 0) {
          attrs.removeAttribute(key);
        }
        else {
          attrs.addAttribute(key, cleanedNested);
        }
      }
    }
  }

  /** @return true if {@code attrs} contains a nested tag (such as {@code <span>}) carrying an
   * inline {@code background-color} or {@code background} style that would mask a change-mode background */
  public static boolean hasNestedInlineBackground(AttributeSet attrs) {
    for (Enumeration<?> names = attrs.getAttributeNames(); names.hasMoreElements(); ) {
      Object key = names.nextElement();
      if (key == AttributeSet.ResolveAttribute) {
        continue;
      }
      Object value = attrs.getAttribute(key);
      if (value instanceof AttributeSet nested) {
        if (nested.isDefined(CSS.Attribute.BACKGROUND_COLOR) || nested.isDefined(StyleConstants.Background)) {
          return true;
        }
        Object styleObj = nested.getAttribute(HTML.Attribute.STYLE);
        if (styleObj != null && !stripBackgroundAndLineThroughFromCss(styleObj.toString()).equals(styleObj.toString().trim())) {
          return true;
        }
      }
    }
    return false;
  }

  private static void removeLineThroughDecoration(MutableAttributeSet attrs) {
    Object textDecoration = attrs.getAttribute(CSS.Attribute.TEXT_DECORATION);
    if (textDecoration != null && textDecoration.toString().equalsIgnoreCase(INDIKATOR_GELOESCHT_MARKIERT)) {
      attrs.removeAttribute(CSS.Attribute.TEXT_DECORATION);
    }
  }

  private static String stripBackgroundAndLineThroughFromCss(String style) {
    List<String> kept = new ArrayList<>();
    for (String declaration : style.split(";")) {
      String trimmed = declaration.trim();
      if (trimmed.isEmpty()) {
        continue;
      }
      int colon = trimmed.indexOf(':');
      if (colon < 0) {
        continue;
      }
      String prop = trimmed.substring(0, colon).trim().toLowerCase(Locale.ROOT);
      String val = trimmed.substring(colon + 1).trim().toLowerCase(Locale.ROOT);
      if (prop.equals("background-color") || prop.equals("background")) {
        continue;
      }
      if (prop.equals("text-decoration") && val.equals(INDIKATOR_GELOESCHT_MARKIERT)) {
        continue;
      }
      kept.add(trimmed);
    }
    return String.join("; ", kept);
  }
}
