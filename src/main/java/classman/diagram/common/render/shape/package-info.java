/**
 * Lays out and draws the free shapes of {@code common.model.v001.shape}: box, ellipse, text field and icon. They live in
 * {@code common} because the sketch diagram and, for the box, the class and sequence diagrams draw them. The shapes
 * stay together, not the box alone, since the layouter tells the kinds apart in the text area, the padding, the frame and
 * the change marks, and splitting it would copy that logic.
 */
package classman.diagram.common.render.shape;
