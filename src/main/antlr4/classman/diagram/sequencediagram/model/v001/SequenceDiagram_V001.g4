grammar SequenceDiagram_V001;
// ============================================================
// Classman sequence diagram text format, version 001 (draft) — maps 1:1 to SequenceDiagramModel_V001
//
// First line of a file: JSON envelope comment, skipped like any comment, read separately:
//   // {"classmanVersion":"0.1","modelType":"SequenceDiagramModel_V001"}
// The first word of a source, sequencediagram, tells which grammar reads it. The envelope is
// information about the version only.
//
// The diagram may have a name and an ID, both optional and in this order:  sequencediagram "Name" (0a1b2c3d) { ... }
//
// The diagram may start with settings { zoom=150 }, what the editor wants to remember about it (zoom in percent when it
// was closed last). The renderer ignores the settings.
//
// Names: unquoted if made of letters, digits, '_' and '-' or '/' between letters, else in double quotes.
// Keywords can't be unquoted lifeline names. As types they work unquoted.
//
// Elements, in the order of the source:
//   lifeline Employee (11111111) at(40) : Person
//   actor Customer (55555555) at(130)
//   lifeline Portal (22222222) at(220) width=140 : "Time Portal" type(0a0b0c0d)
//   lifeline Backend (33333333) <<Service>> : Store {OWNER=hr, TIER=2}
//   message (aaaaaaa1) 11111111 -> 22222222 "submit request"
//   message (aaaaaaa2) y=120 11111111 -> 22222222 "submit request"
//   destroy (ddddddd1) y=300 33333333
//   message (aaaaaaa3) 22222222 -> 33333333 "ask" leaves(eeeeee01) arrives(eeeeee02)
//   async (aaaaaaa3) 22222222 -> 33333333 "notify"
//   return 22222222 -> 11111111 "balance ok"
//   message 22222222 -> lost "timeout"
//   destroy (ddddddd1) 33333333
//   fragment (fffffff1) y=200 alt covers 11111111 22222222 {
//       operand (0f000001) height=80 "balance ok" at(10%, 20%) {
//           message 22222222 -> 33333333 "book"
//       }
//       operand "else" {
//           message 22222222 -> 11111111 "reject"
//       }
//   }
//   activation (eeeeee01) change(added, yellow) 33333333 from a1 to a2
//   activation 33333333 from a1
//   activation 33333333 from a1 to a2 extend=12
//   async (aaaaaaa4) 22222222 -> 11111111 "notify" at(70%, -14)
//   async found at(320) -> 33333333 "alarm"
//   note (bbbbbbb1) at(300, 90) width=140 "Check the balance"
//   anchor (cccccc01) bbbbbbb1 -- 22222222
//   anchor bbbbbbb1 -- 22222222 route bbbbbbb1.right@10 (120, 40) 22222222.bottom@20
//
// Rules the renderer applies, not expressed in the grammar:
//   * The order of the messages and returns in the source is the time, from top to bottom.
//   * y=N behind the ID and the change mark of a message, return or destroy is the y of its arrow (of the X of a destroy).
//     Without it the event stands directly below the one before, a gap of air between its text and the arrow above. With it
//     the event stands there, as close to the one before as its text stays clear of that arrow; a y which would put it
//     higher is raised to that (a destroy and a create keep the usual distance). The order in the source stays the time,
//     the layout never swaps events.
//   * leaves(id) and arrives(id) behind the text of a message name the activations (by their IDs) which the start and the
//     end of its arrow hang at. Without them an end hangs at the activation which the message starts or ends, else at the
//     innermost activation of its lifeline at the y of the arrow. The editor always writes them, because which activation
//     an arrow belongs to is content (which execution calls whom), also where that rule would pick the right one. A file
//     written by hand or by an agent may leave them out, e.g. when an arrow hangs at the outer activation of a nested one
//     and meets the row of the inner one. The activation must stand on the lifeline of that end, and a lost or found end,
//     and the end of a create or a delete, have no activation. An end must stand at its activation, between the top and the
//     bottom of the bar: the bar ends at its end message plus extend=N, so a message behind that one needs an extend= which
//     reaches it, else the arrow hangs in the air and the sanitizer reports the diagram as broken. The bar which a self
//     message starts must lie inside of the bar which that message leaves, else the sanitizer reports it too.
//   * message is a synchronous call (solid line, filled arrowhead), async an asynchronous message (solid line, open
//     arrowhead), return the answer to a call (dashed line, open arrowhead). All three have the same parts.
//   * A message or async can be lost, its arrow ends in a filled dot which belongs to no lifeline, or found, its arrow
//     starts in such a dot. The dot stands right of the lifeline at the other end, or where at(x) puts its middle.
//     A return can't be lost or found, and a message has at most one open end.
//   * A message or async can start and end at the same lifeline (a self message, 22222222 -> 22222222). It is drawn as a
//     loop to the right of the lifeline: out of the bar it leaves, down by a fixed height, back to the bar it arrives at.
//     The text stands above the arrow which leaves; the row takes the height of the loop. A message starts a bar at its
//     arrival, so an activation from the self message (activation 22222222 from a2 to a2) is the nested bar, and the
//     start of the arrow hangs at the bar which covers it, see leaves(id). An async arrives at the bar it left. A return,
//     create or delete can't start and end at the same lifeline.
//   * create (a2) 11111111 -> 44444444 constructs the lifeline at its end: a dashed line with an open arrowhead which ends
//     at the middle of the left or right side of the head of that lifeline (of an actor: at its arms). The head stands
//     lower then, its y is derived and never in the source. It can't be lost or found. A lifeline is the target of at
//     most one create, and the create must be the first message which touches the lifeline, else the layouter reports
//     an error.
//   * delete (a3) 11111111 -> 44444444 destroys the lifeline at its end: a solid line with a filled arrowhead which ends in
//     an X on the lifeline, and the lifeline ends there. It can't be lost or found. A lifeline is the target of at most
//     one delete, and the delete must be the last message which touches the lifeline, else the layouter reports an error.
//   * destroy (d1) 44444444 is the other way to end a lifeline, without an arrow: an X on the lifeline in a row of the time
//     of its own, as high as a message without text. It can have an ID and a change mark like a message. The same rule: at
//     most one delete or destroy per lifeline, and it must be the last event on it.
//   * The text of a message stands centered above its arrow. A text which the user has moved has a place behind it (and
//     behind its change mark) at(40%, -12): the percent of the length of the arrow from its start and the distance from
//     the line, positive to the left of it seen from the start to the end. Beyond the ends of the arrow it is
//     at(340, -12): the percent sign is missing and the number is the distance in units from the start, negative before
//     it. The middle of the text stands there. The row
//     of the message and the space the arrow takes stay as if the text stood above it. A place is written only for a
//     text which exists.
//   * An actor is a lifeline which is drawn as a figure with its texts below it, instead of a box. It has the same
//     parts as a lifeline and is spelled the same, only with the keyword actor.
//   * A lifeline has the same style(...) as a note, behind width= and before the stereotype:
//     lifeline Portal style(fill="#e8f0ff", linecolor="#003399") <<Service>> : Store. Its parts are the fill of the head,
//     the color of the text, the color of the lines of the head and of the dashed line, the font and the font size. The
//     activations of the lifeline have the fill and the line color of its head (its style, else its configuration).
//   * A stereotype <<Name>> stands behind the style and before the type, as a row above the name. <<:name>> refers to a
//     configuration of the host application (label, icon, colors), a text without the colon is free text. Same rules
//     as in ClassDiagram_V001.g4.
//   * Tagged values {KEY=value, ...} come last, behind the type, and are shown as one row {KEY=value} each below the
//     type. Same rules as in ClassDiagram_V001.g4. A row which is too wide for a head with its own width is cut off.
//   * at(x) is the horizontal position of the middle of a lifeline and gives their order and distance. A lifeline
//     without it is placed right of the previous one with a default gap.
//   * width=N is the width of the head of a lifeline. Without it the texts decide. The name is wrapped at spaces, the
//     type stays in one line, and the head is never narrower than the widest word of the name or the whole type.
//   * A note has its own place at(x, y), the top left corner in the pixels of the diagram, and does not take part in the
//     time of the messages. A note without it is placed in a column right of everything else, the unplaced notes
//     one below the other in source order. y may be negative: the note then stands above the heads of the lifelines (a title,
//     a box around lifelines), which the editor allows for notes only; x is not negative in the editor. width=N and the text work as in a note of ClassDiagram_V001.g4.
//   * A note has the same style(...) as a note of ClassDiagram_V001.g4, behind width= and before its text:
//     note style(fill="#fff2b3", textcolor="#222222", linecolor="#cc0000", font=Roboto, fontsize=14) "text".
//   * A note is attached to what it is about by an anchor line, an element of its own like a message which names the
//     note and the target by their IDs: anchor bbbbbbb1 -- 22222222. The target is a lifeline, a message, a
//     return, an activation or a fragment (the line ends at the border of its box, on the way to its middle). The note and the target need an ID. Like a message it can have an ID and a change mark: anchor
//     (cccccc01) change(added, yellow) bbbbbbb1 -- 22222222. Where the line ends is computed by the renderer, unless
//     the line has a route.
//   * A route gives an anchor line waypoints (absolute pixel points) and fixes its ends, as in ClassDiagram_V001.g4:
//     the start at a point of the border of the note (noteId.side@offset, offset in pixels from the start of the
//     side), the end at a point of the border of the head of a lifeline (lifelineId.side@offset), of the dashed line of
//     a lifeline, of the arrow of a message (id@40%, percent of its length) or of the border of the box of a fragment
//     (fragmentId.side@offset). A percent sign behind the offset (activationId.right@30%) makes it a percent of the length
//     of the side, so the point moves with the side when the box is resized. A single anchor belongs to the start if
//     it names the note, else to the end. An end without an anchor is computed. An anchor which doesn't fit the target
//     is ignored by the renderer.
//   * A fragment (combined fragment) is a block of events: messages, destroys and further fragments. It is an event of the
//     time itself, so it stands where the source puts it, and the events of its operands are the time of the diagram in
//     the order of the source, depth first. Activations, notes and anchor lines never stand inside of a fragment. The
//     operator is one of alt, opt, loop, par, break, critical, neg, assert, ignore, consider, seq, strict, group; ref is left out
//     on purpose. group is no operator of the UML: it only frames events which belong together, its pentagon shows the text
//     instead of the word (the word as long as there is no text) and the editor gives it one operand. A fragment has at least one operand, which are drawn one below the other. The operator and its text
//     stand in the pentagon at the top left corner, the guard of an operand in square brackets (the brackets belong to the
//     drawing, the model stores the text between them). covers names the lifelines the box spans, which stays so when
//     they move: the box follows them. Without covers the box spans the lifelines which the events inside touch, a
//     fragment with neither spans all lifelines; lifelines between the named ones stand inside of the box, and so does
//     everything which reaches out (self loops, lost and found dots, texts of messages, fragments inside), plus a margin
//     on each side, which is why a fragment inside of another one stands inset in it. A message must stand wholly inside
//     or outside one operand and a message into a nested fragment is not allowed (the layout doesn't check this yet).
//     The box starts at its y, if it is not above the row below the event before, and each operand has a header row for
//     its guard (the first one also for the pentagon) and ends below its last event, but at least as high as a bar, or as
//     height=N says if that is more; the next operand starts there, behind a dashed line. y=N is the y of the top of
//     the box, height=N the height of an operand
//     box; the layout fills in what they don't give. at(10%, 20%) puts the guard: the percent of the width and of the
//     height of the operand box from its top left corner; a guard which doesn't fit the box is moved left, but not
//     left of the pentagon in the first operand. Fragments and
//     operands have an ID and a change mark like a message, the guard a text change mark, was(...), like a message text;
//     moving a guard, changing a width or a height is no change which a change set tracks. left=N and right=N behind covers
//     push the left and the right side of the box out: N is the distance in pixels from the middle of the leftmost
//     (rightmost) covered lifeline to the side, so that the box still follows its lifelines when they move. A side
//     never stands inside of what the box has to enclose (events, fragments inside), so a smaller N than that changes
//     nothing, a larger one widens the box up to a margin before the next lifeline which the fragment doesn't cover.
//     This lets the user push the box left so that the pentagon stands beside the leftmost lifeline instead of on it.
//     Moving a side is no change which a change set tracks either.
//   * A box is a colored area with an optional text, written as in SketchDiagram_V001.g4 (place, size, radius, look of
//     the text, style, outline). It is drawn below every other part of the diagram, the boxes among themselves in the
//     order of the source, the last one on top. It takes no part in the time: its place is always given, in the
//     pixels of the diagram, and it doesn't move when events are added or removed. No message or anchor line ends at it.
//     box (b1b1b1b1) at(40, 30) size(400, 260) radius=12 style(fill="#e8f0ff") line(width=2, dashed) "Billing"
//   * A link is an icon with a name below it which leads somewhere else, written as in the other diagram forms:
//     link (c1c1c1c1) at(40, 30) <<sequencediagram>> "classman://#bbbbbbbb,Konto eroeffnen". The URL is a string, its place
//     is required, the stereotype (classdiagram, sequencediagram, sketchdiagram, no ID) gives the icon of a link to a
//     diagram of this document, whose name is the one in the URL. Any other URL has the name behind it as a string:
//     link at(300, 30) "http://example.org" "Example". It can be attached like a note, by an anchor line which starts at
//     its ID: anchor c1c1c1c1 -- 11111111.
//   * A message refers to its two lifelines by their IDs, written bare (without parentheses, unlike the ID of the
//     element itself). The lifelines need an ID for that.
//   * The type of a lifeline is free text. type(id) is behind the text (and its change mark) and refers to the class of
//     a class model which the type stands for (stand-alone Classman only). It only exists together with a type text.
//   * IDs of lifelines and messages are optional, except that a lifeline needs one to take part in a message.
//   * A change mark change(added, yellow) or change(removed, blue) follows the ID of a lifeline, message or note.
//   * A text change mark was(yellow, "old text") follows the text it belongs to: the diagram name, lifeline name,
//     lifeline type, message text, note text. Same rules as in ClassDiagram_V001.g4. A removed type or message text stays as an
//     empty string with the mark.
//   * Strings are in double quotes. Escapes as in ClassDiagram_V001.g4.
//
// The rules for names, strings, IDs and change marks are the same as in ClassDiagram_V001.g4 on purpose: each
// grammar is complete on its own, so the shared core is repeated here and not imported.
// ============================================================

// ============================================================
// Parser rules
// ============================================================

sequenceDiagram
    : SEQUENCEDIAGRAM (diagramName nameChange=textChange?)? diagramId=ELEMENT_ID? LBRACE settingsSpec? element* RBRACE EOF
    ;

// Settings of the diagram which belong to the editor and not to the picture: optional, and the renderer ignores them.
settingsSpec
    : SETTINGS LBRACE settingEntry* RBRACE
    ;

settingEntry
    : ZOOM EQUALS NUMBER
    ;

diagramName
    : NAME
    | HEX_ID
    | QUOTED_STRING
    ;

element
    : lifeline
    | event
    | note
    | anchorLine
    | activation
    | box
    | link
    ;

// What takes a row of the time. The source order is the time, so a fragment, which encloses events, is a block.
event
    : message
    | destroy
    | combinedFragment
    ;

// ------------------------------------------------------------ lifelines

// Fixed order. The style is optional, like the one of a note. The stereotype is optional, like in a class head: its change mark, its ID and the mark of the stereotype
// as a whole come behind its text. The type is optional, its change mark and the reference to a class come behind its text.
// The tagged values come last, as in ClassDiagram_V001.g4.
lifeline
    : kind=(LIFELINE | ACTOR) name nameChange=textChange? lifelineId=ELEMENT_ID? lifelineMark=changeMark? position? widthSpec?
      styleSpec?
      (STEREOTYPE stereotypeChange=textChange? stereotypeId=ELEMENT_ID? stereotypeMark=changeMark?)?
      lifelineType? taggedValues?
    ;

lifelineType
    : COLON wordOrString typeChange=textChange? typeReference?
    ;

// {TABLENAME=helpversion} or {A=1, B=2}, as in ClassDiagram_V001.g4. A lifeline has no body, so a { after the lifeline
// always starts tagged values. Like an info of an attribute, a tagged value is a list entry which can be added or
// removed as a whole, change(removed, yellow), and keeps its text then; or its key or value can be changed, was(...).
// The value may be missing, a tag which only has a key is written {persistent=}.
taggedValues
    : LBRACE taggedValue (COMMA taggedValue)* RBRACE
    ;

taggedValue
    : word keyChange=textChange? EQUALS (word | NUMBER | QUOTED_STRING)? valueChange=textChange? changeMark?
    ;

typeReference
    : TYPE ELEMENT_ID
    ;

position
    : AT LPAREN NUMBER RPAREN
    ;

widthSpec
    : WIDTH EQUALS NUMBER
    ;

// The look of a lifeline or note. A color is a string "#rrggbb" or "#rrggbbaa", the font a word, the font size a number, which the
// parser checks. Each entry may stand once.
styleSpec
    : STYLE LPAREN styleEntry (COMMA styleEntry)* RPAREN
    ;

styleEntry
    : colorKey=(FILL | TEXTCOLOR | LINECOLOR) EQUALS QUOTED_STRING
    | FONT EQUALS word
    | FONTSIZE EQUALS NUMBER
    ;

// ------------------------------------------------------------ messages

message
    : kind=(MESSAGE | ASYNC | RETURN | CREATE | DELETE) ELEMENT_ID? changeMark? ySpec? messageEnds
      (text=QUOTED_STRING textChange? textPlace=labelPosition?)? leavesSpec? arrivesSpec?
    ;

// leaves(eeeeee01) and arrives(eeeeee02) name the activation which the start and the end of the arrow hang at, by the
// ID of the activation. Without them the end hangs at the activation which the message starts or ends, else at the
// innermost activation of its lifeline at the y of the arrow. The editor always writes them (the activation an arrow
// belongs to is content), a file by hand or by an agent may leave them out, which is the rule for the arrows which don't
// name one. They matter where that rule would pick the wrong activation, e.g. the outer one of a nested pair. The
// activation must stand on the lifeline of that end.
leavesSpec
    : LEAVES ELEMENT_ID
    ;

arrivesSpec
    : ARRIVES ELEMENT_ID
    ;

// y=120 is the y of the arrow of a message, or of the X of a destroy, in the pixels of the diagram. Without it the event
// stands directly below the one before. The order in the source stays the time: a y which would put the event so high that
// its text touches the arrow of the one before is raised until it is clear of it.
ySpec
    : Y EQUALS NUMBER
    ;

// The text of a message which the user has moved: at(40%, -12) is 40 percent of the length of the arrow from its start,
// 12 units to the right of it (seen from the start to the end of the arrow; a positive number is left of it). A text
// which the user has put beyond the start or the end of the arrow has no percent sign: at(340, -12) is 340 units from
// the start of the arrow, measured along its extension (a negative number is before the start). It says where the
// middle of the text stands. A text without it stands centered above the arrow.
labelPosition
    : AT LPAREN NUMBER PERCENT? COMMA NUMBER RPAREN
    ;

// Both ends are lifelines, or one end is open: a lost message ends in a dot which belongs to no lifeline, a found message
// starts in one. The dot has an optional place at(x), the x of its middle in the pixels of the diagram.
messageEnds
    : from=HEX_ID ARROW to=HEX_ID
    | from=HEX_ID ARROW lostEnd
    | foundEnd ARROW to=HEX_ID
    ;

lostEnd
    : LOST position?
    ;

foundEnd
    : FOUND position?
    ;

// ------------------------------------------------------------ destroy

// The end of a lifeline which no message causes: an X on the lifeline in a row of the time of its own, like a message
// without text.
destroy
    : DESTROY ELEMENT_ID? changeMark? ySpec? HEX_ID
    ;

// ------------------------------------------------------------ combined fragments

// A box around events of some lifelines, divided into operands: fragment (f1) alt "text" covers 11111111 22222222 { ... }.
// The operator is a plain word which the parser checks against the list in FragmentOperator_V001, so none of them is
// reserved. The text behind it is shown with it (for loop the repeat counts). covers names the lifelines the box spans
// by their IDs, bare like the ones of a message; without it the layout derives them from the events inside. y=N is
// the y of the top of the box, as for a message; without it the box starts directly below the event before. The box
// ends where its last operand ends. left=N and right=N push a side of the box out, N pixels from the middle of the
// leftmost (rightmost) covered lifeline, see the rules above; they follow covers, or the text if covers is missing.
// The style(...) of a fragment stands behind the operator and before the text, as for a note: fragment (f1) alt
// style(fill="#e8f0ff", linecolor="#003399") "text". Its parts are the background of the pentagon and of the operands
// which no change set marks, the color of the texts, the color of the lines of the box and of the pentagon, the font and
// the font size of all texts of the fragment.
// A stereotype stands behind the style and before the text, with the same marks, ID and rules as the one of a lifeline:
// fragment (f1) alt <<:db_configured>> "tenant". It REPLACES the word of the operator in the pentagon and stands before the
// text, the icon of a configuration of the host follows the text. A configuration without a label shows no row: with an
// icon and without a text the pentagon shows only the icon. A reference which the host doesn't know is shown as written,
// with the icon which says so. The colors of the configuration are the fill, the line color and the text color of the
// fragment where its own style has none.
combinedFragment
    : FRAGMENT fragmentId=ELEMENT_ID? fragmentMark=changeMark? ySpec? operator=NAME styleSpec?
      (STEREOTYPE stereotypeChange=textChange? stereotypeId=ELEMENT_ID? stereotypeMark=changeMark?)?
      fragmentText=QUOTED_STRING? coversSpec? leftSpec? rightSpec?
      LBRACE operand+ RBRACE
    ;

leftSpec
    : LEFT EQUALS NUMBER
    ;

rightSpec
    : RIGHT EQUALS NUMBER
    ;

coversSpec
    : COVERS HEX_ID+
    ;

// One part of a fragment, with the events of the case it covers. The guard is the text in square brackets which tells
// the case ("balance ok" is shown as [balance ok]): the text is stored without the brackets, a removed guard stays as
// an empty string with the mark, like a removed message text. height=N is the height of the operand box in pixels,
// without it the contents decide. at(10%, 20%) is where the user has put the guard, the percent of the width and of
// the height of the operand box; it says where the top left corner of the text stands. A guard stands in the top left
// corner without it. Events only: activations, notes and anchor lines stand at the top level of the source, because
// they aren't events of the time or can span the borders of a fragment.
operand
    : OPERAND ELEMENT_ID? changeMark? heightSpec? (guard=QUOTED_STRING guardChange=textChange? guardPlace?)? LBRACE event* RBRACE
    ;

heightSpec
    : HEIGHT EQUALS NUMBER
    ;

guardPlace
    : AT LPAREN NUMBER PERCENT COMMA NUMBER PERCENT RPAREN
    ;

// ------------------------------------------------------------ activations

// An activation shows that a lifeline is busy processing, drawn as a bar on the lifeline, from the message which starts it
// (usually the call) to the message which ends it (usually the return), both named by their ID. The message which ends it
// may be missing: the bar runs to the end of the lifeline (its destroy, else the bottom). An activation is no event of the
// time and stands at the top level of the source, never inside the block of a fragment, because it can span the borders of
// one. extend=N lets the bar reach N units further down than the message which ends it needs, which the user sets by
// dragging the bottom of the bar. It needs an ending message.
activation
    : ACTIVATION ELEMENT_ID? changeMark? lifelineRef=HEX_ID FROM fromRef=HEX_ID (TO toRef=HEX_ID extendSpec?)?
    ;

extendSpec
    : EXTEND EQUALS NUMBER
    ;

// ------------------------------------------------------------ notes

// Like a note of ClassDiagram_V001.g4. It has its own place at(x, y), the top left corner.
note
    : NOTE ELEMENT_ID? changeMark? notePosition? widthSpec? styleSpec? QUOTED_STRING textChange?
    ;

notePosition
    : AT LPAREN NUMBER COMMA NUMBER RPAREN
    ;

// ------------------------------------------------------------ anchor lines

// The dashed line from a note to a lifeline, message, return or fragment, as in ClassDiagram_V001.g4.
anchorLine
    : ANCHOR ELEMENT_ID? changeMark? noteRef=HEX_ID LINE targetRef=HEX_ID attachRoute?
    ;

// Waypoints of a dashed line from a note to its target, and optionally anchors which fix its start (on the note) and
// its end (on the target). An end without anchor is computed. A single anchor belongs to the start if it names the
// note, to the end if it names the target, which the parser checks. The end on a message or on the line of a lifeline
// is a point of it, given in percent of its length, the start is never one.
attachRoute
    : ROUTE attachAnchor waypoint* attachAnchor?
    | ROUTE waypoint+ attachAnchor?
    ;

attachAnchor
    : anchor
    | linePoint
    ;

linePoint
    : HEX_ID AT_SIGN NUMBER PERCENT
    ;

anchor
    : HEX_ID DOT side AT_SIGN NUMBER PERCENT?
    ;

side
    : TOP
    | RIGHT
    | BOTTOM
    | LEFT
    ;

waypoint
    : LPAREN NUMBER COMMA NUMBER RPAREN
    ;

// ------------------------------------------------------------ boxes

// A colored area below all other parts of the diagram, the box of SketchDiagram_V001.g4 with the same rules. Fixed
// order: place, size, the look of the text, the look of the shape, the text. The text is optional.
box
    : BOX shapeHead radiusSpec? textLook styleSpec? outlineSpec? shapeText?
    ;

shapeHead
    : ELEMENT_ID? changeMark? placeSpec extentSpec
    ;

shapeText
    : QUOTED_STRING textChange?
    ;

placeSpec
    : AT LPAREN NUMBER COMMA NUMBER RPAREN
    ;

// size(120, 60) is the minimum size, width=160 only the width, the height is then the one of the text.
extentSpec
    : sizeSpec
    | widthSpec
    ;

sizeSpec
    : SIZE LPAREN NUMBER COMMA NUMBER RPAREN
    ;

radiusSpec
    : RADIUS EQUALS NUMBER
    ;

textLook
    : alignSpec? BOLD? ITALIC?
    ;

alignSpec
    : ALIGN LPAREN horizontal=(LEFT | CENTER | RIGHT) COMMA vertical=(TOP | MIDDLE | BOTTOM) RPAREN
    ;

// line(width=2, dashed, sketchy): the width in pixels, the pattern and the hand-drawn look. Each may stand once, dashed
// and dotted exclude each other.
outlineSpec
    : LINE_WORD LPAREN outlineEntry (COMMA outlineEntry)* RPAREN
    ;

outlineEntry
    : WIDTH EQUALS NUMBER
    | DASHED
    | DOTTED
    | SKETCHY
    ;

// ------------------------------------------------------------ marks and words

changeMark
    : CHANGE LPAREN changeType=word COMMA changeSet=wordOrString RPAREN
    ;

// was(yellow, Old): the text in front of the mark is the new one, Old the text before. The backup is optional.
// A bare number, range or star is accepted as the backup because the writer writes them bare.
textChange
    : WAS LPAREN changeSet=wordOrString (COMMA backup=backupText)? RPAREN
    ;

backupText
    : wordOrString
    | bareMultiplicity
    ;

bareMultiplicity
    : NUMBER (DOTDOT (NUMBER | STAR))?
    | STAR
    ;

wordOrString
    : word
    | QUOTED_STRING
    ;

name
    : NAME
    | HEX_ID
    | QUOTED_STRING
    ;

// ------------------------------------------------------------ links

// A link to another place, shown as an icon with a name below it. The URL is a string, because // starts a comment.
// "classman://#0a1b2c3d,Name" leads to the diagram of this document with that ID, and the stereotype (classdiagram,
// sequencediagram or sketchdiagram, written by its name without ID) gives the icon of its kind. The name of such a link
// is the one in the URL; the string behind the URL is the name of every other link. The place is required.
link
    : LINK linkId=ELEMENT_ID? changeMark? placeSpec STEREOTYPE? linkUrl=QUOTED_STRING linkName=QUOTED_STRING?
    ;

// A plain word, including the keywords: they are only reserved where a lifeline name is expected.
word
    : plainWord
    | CHANGE
    | WAS
    ;

plainWord
    : NAME
    | HEX_ID
    | SEQUENCEDIAGRAM | SETTINGS | ZOOM | LIFELINE | ACTOR | MESSAGE | ASYNC | RETURN | CREATE | DELETE | DESTROY | LOST | FOUND | NOTE | ANCHOR | ROUTE | TOP | RIGHT | BOTTOM | LEFT | TYPE | AT | WIDTH
    | ACTIVATION | FROM | TO | EXTEND | Y | LEAVES | ARRIVES | FRAGMENT | OPERAND | COVERS | HEIGHT
    | STYLE | FILL | TEXTCOLOR | LINECOLOR | FONT | FONTSIZE
    | BOX | SIZE | RADIUS | ALIGN | CENTER | MIDDLE | BOLD | ITALIC | LINE_WORD | DASHED | DOTTED | SKETCHY | LINK
    ;

// ============================================================
// Lexer rules
// ============================================================

SEQUENCEDIAGRAM : 'sequencediagram' ;
SETTINGS     : 'settings' ;
ZOOM         : 'zoom' ;
LIFELINE     : 'lifeline' ;
ACTOR        : 'actor' ;
MESSAGE      : 'message' ;
ASYNC        : 'async' ;
RETURN       : 'return' ;
CREATE       : 'create' ;
DELETE       : 'delete' ;
DESTROY      : 'destroy' ;
ACTIVATION   : 'activation' ;
FROM         : 'from' ;
TO           : 'to' ;
LOST         : 'lost' ;
FOUND        : 'found' ;
NOTE      : 'note' ;
ANCHOR       : 'anchor' ;
ROUTE        : 'route' ;
TOP          : 'top' ;
RIGHT        : 'right' ;
BOTTOM       : 'bottom' ;
LEFT         : 'left' ;
TYPE        : 'type' ;
WAS          : 'was' ;
CHANGE       : 'change' ;
AT           : 'at' ;
WIDTH        : 'width' ;
EXTEND       : 'extend' ;
Y            : 'y' ;
LEAVES       : 'leaves' ;
ARRIVES      : 'arrives' ;
FRAGMENT     : 'fragment' ;
OPERAND      : 'operand' ;
COVERS       : 'covers' ;
HEIGHT       : 'height' ;
STYLE       : 'style' ;
FILL         : 'fill' ;
TEXTCOLOR    : 'textcolor' ;
LINECOLOR    : 'linecolor' ;
FONT         : 'font' ;
FONTSIZE     : 'fontsize' ;
CENTER       : 'center' ;
BOX          : 'box' ;
SIZE         : 'size' ;
RADIUS       : 'radius' ;
ALIGN        : 'align' ;
MIDDLE       : 'middle' ;
BOLD         : 'bold' ;
ITALIC       : 'italic' ;
LINE_WORD    : 'line' ;
DASHED       : 'dashed' ;
DOTTED       : 'dotted' ;
SKETCHY      : 'sketchy' ;
LINK         : 'link' ;

ARROW        : '->' ;
LINE         : '--' ;
DOT          : '.' ;
AT_SIGN      : '@' ;
PERCENT      : '%' ;
DOTDOT       : '..' ;
STAR         : '*' ;
COMMA        : ',' ;
COLON        : ':' ;
EQUALS       : '=' ;
LPAREN      : '(' ;
RPAREN       : ')' ;
LBRACE       : '{' ;
RBRACE       : '}' ;

// <<Entity>>
STEREOTYPE   : '<<' ~[>\r\n]+ '>>' ;

// Element ID: 8 lower-case hex characters in parentheses, like Specman step IDs, e.g. (04de91aa).
ELEMENT_ID   : '(' HEX HEX HEX HEX HEX HEX HEX HEX ')' ;

// Reference to the ID of an element, without parentheses. Defined before NUMBER and NAME so that it wins over
// them when a word of exactly 8 hex characters is read. Where a name or word is expected the parser accepts it
// as one (rules name, word, diagramName), so such a word still works as a lifeline name.
HEX_ID       : HEX HEX HEX HEX HEX HEX HEX HEX ;

// Signed integer: the position of a lifeline and the numbers of a bare backup text.
NUMBER       : '-'? [0-9]+ ;

NAME         : [\p{L}_] [\p{L}\p{N}_]* (('-' | '/') [\p{L}\p{N}_]+)* ;

// Names, types and texts with spaces. A quote or backslash inside is escaped by a backslash.
// A backtick can't be written as it is, see the escapes in ClassDiagram_V001.g4.
QUOTED_STRING : '"' ( ~["\\`] | '\\' . )* '"' ;

WS           : [ \t\r\n]+ -> skip ;
LINE_COMMENT : '//' ~[\r\n]* -> skip ;

fragment HEX : [0-9a-f] ;
