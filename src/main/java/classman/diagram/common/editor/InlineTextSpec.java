package classman.diagram.common.editor;

import classman.diagram.common.render.TextFont;

import java.awt.Color;
import java.awt.geom.Rectangle2D;

/** What the text field for typing a text of a diagram needs to know: where the text is and how it looks, so that the
 * field lies over it and looks like it. */
public final class InlineTextSpec {
  /** The content the field starts with. */
  public final String content;
  /** The area of the text in the diagram, or where it would be. */
  public final Rectangle2D textArea;
  /** The area of the box around the text, null unless the text is wrapped at the width of its box. */
  public final Rectangle2D boxArea;
  public final TextFont font;
  public final boolean bold;
  /** True if the text is centered, false if it starts at the left. */
  public final boolean centered;
  /** True if the text ends at the right, which only a text wrapped at the width of its box can do. */
  public final boolean rightAligned;
  /** True if a centered text which has several lines is flush left instead: the block stays where it was centered. */
  public final boolean flushLeftWhenSeveralLines;
  /** True if the text is wrapped at the width of its box, false if the box grows with the text. */
  public final boolean wrapped;
  /** True if there is no text yet, and the diagram shows a dashed rectangle in its place. */
  public final boolean placeholder;
  /** True if the text is one line: line breaks which are typed or pasted become blanks. */
  public final boolean singleLine;
  /** The width in pixels at zoom 1 which the field has at least. */
  public final int minFieldWidth;
  /** What the diagram draws in front of and behind the text, which the user doesn't type, empty for none. */
  public final String prefix;
  public final String suffix;
  /** The pale color of the change set which tracks changes, null if changes are not tracked. */
  public final Color trackedColor;
  /** The color of the text and of the background which the diagram draws it in, for a field which is to look like it.
   * Null for the usual field: black on white. Changes which are tracked take the background. */
  public final Color textColor;
  public final Color fillColor;

  public InlineTextSpec(String content, Rectangle2D textArea, Rectangle2D boxArea, TextFont font, boolean bold,
                        boolean centered, boolean flushLeftWhenSeveralLines, boolean wrapped, boolean placeholder, boolean singleLine, int minFieldWidth,
                        String prefix, String suffix, Color trackedColor) {
    this(content, textArea, boxArea, font, bold, centered, false, flushLeftWhenSeveralLines, wrapped, placeholder,
      singleLine, minFieldWidth, prefix, suffix, trackedColor);
  }

  public InlineTextSpec(String content, Rectangle2D textArea, Rectangle2D boxArea, TextFont font, boolean bold,
                        boolean centered, boolean rightAligned, boolean flushLeftWhenSeveralLines, boolean wrapped,
                        boolean placeholder, boolean singleLine, int minFieldWidth, String prefix, String suffix,
                        Color trackedColor) {
    this(content, textArea, boxArea, font, bold, centered, rightAligned, flushLeftWhenSeveralLines, wrapped, placeholder,
      singleLine, minFieldWidth, prefix, suffix, trackedColor, null, null);
  }

  private InlineTextSpec(String content, Rectangle2D textArea, Rectangle2D boxArea, TextFont font, boolean bold,
                         boolean centered, boolean rightAligned, boolean flushLeftWhenSeveralLines, boolean wrapped,
                         boolean placeholder, boolean singleLine, int minFieldWidth, String prefix, String suffix,
                         Color trackedColor, Color textColor, Color fillColor) {
    this.content = content;
    this.textArea = textArea;
    this.boxArea = boxArea;
    this.font = font;
    this.bold = bold;
    this.centered = centered;
    this.rightAligned = rightAligned;
    this.flushLeftWhenSeveralLines = flushLeftWhenSeveralLines;
    this.wrapped = wrapped;
    this.placeholder = placeholder;
    this.singleLine = singleLine;
    this.minFieldWidth = minFieldWidth;
    this.prefix = prefix;
    this.suffix = suffix;
    this.trackedColor = trackedColor;
    this.textColor = textColor;
    this.fillColor = fillColor;
  }

  /** @return the same spec for a field which shows its text in the color, on the background, the diagram has it in
   * @param textColor null for the usual one
   * @param fillColor null for the usual one, which is white */
  public InlineTextSpec withColors(Color textColor, Color fillColor) {
    return new InlineTextSpec(content, this.textArea, boxArea, font, bold, centered, rightAligned,
      flushLeftWhenSeveralLines, wrapped, placeholder, singleLine, minFieldWidth, prefix, suffix, trackedColor, textColor,
      fillColor);
  }
}
