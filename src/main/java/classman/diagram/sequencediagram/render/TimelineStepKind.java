package classman.diagram.sequencediagram.render;

/** What the layout does at one point of the time line: lay out an event, or open or close a fragment or an operand. */
enum TimelineStepKind {
    EVENT, FRAGMENT_OPEN, OPERAND_OPEN, OPERAND_CLOSE, FRAGMENT_CLOSE
}
