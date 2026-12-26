/**
 * What the {@code .clm} file and all diagram forms share in version 001: the UML concepts (kinds of classes,
 * attributes, methods, relation types, visibility) and the basics of every element (ID, change marks, style, tagged
 * values, stereotype references, multiplicities).
 * <p>
 * Only what both sides need belongs here. Whatever only the {@code .clm} file needs goes into the package above, what only
 * the layout of diagrams needs into {@code classman.diagram.common.model}, and what only one diagram form needs into that
 * form. This package must not know the {@code .clm} file, which the guardrail tests enforce.
 */
package classman.model.v001.shared;
