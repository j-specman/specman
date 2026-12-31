/**
 * The free shapes: box, ellipse, text field and icon, with their text, its look and their outline. The sketch diagram is
 * made of them; class and sequence diagrams use the box only, as a colored area below their formal parts. The shapes
 * stand together here although only the box is shared, because the layout of a shape ({@code common.render.shape})
 * tells the kinds apart in many places and could not be split without copying its logic. It also keeps the way open for
 * more of the other shapes in the formal diagrams later.
 */
package classman.diagram.common.model.v001.shape;
