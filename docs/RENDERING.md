# GUI extraction

Minecraft 26.3 submits GUI render state through `GuiGraphicsExtractor` and later consumes it through the GUI renderer. Vanilla submitters copy relevant pose and scissor state into their render entries. Local effects push the 2D matrix, extract the relevant element, and pop in a `finally` block.

Buttons transform their visual extraction after vanilla hover computation. The standard background is the insertion point for shine, so vanilla labels and icons can follow it. Slider transformations are scoped to the handle's sprite submission.

Container rendering sets the vanilla hovered slot before drawing the back highlight, slots, and front highlight. jUIce uses the same packed sprites in their original passes. Item-atlas submissions use the local transformed pose while count and cooldown decorations retain their slot anchors. Durability modifies only the foreground width read by the vanilla item bar for tracked items. Durability uses whole GUI pixels and keeps vanilla visibility and color.

The carried item's vanilla stratum is preserved. Its position follows the cursor, and only the model scales around its center. Quick craft previews keep their regular item and decoration extraction. The client uses existing render pipelines and issues no backend-specific state changes.


## Extended surfaces

- Deferred tooltips keep the vanilla positioner. Their background, frame, text, and image submissions share a short inward matrix transform. Background, frame, and standard text also ease their alpha. Embedded images use their original opacity. A change in dimensions adds a bounded inward size response. Cursor-anchored tooltips also follow the cursor: the same matrix translates the tooltip so the corner nearest the cursor trails it by a few GUI pixels, then rotates the tooltip about that corner. Hit testing and the vanilla position are unchanged. Only tooltips placed by the default cursor positioner follow; widget tooltips and other positioner-anchored tooltips stay still. A changed hinge corner or screen starts from rest, and the moved rectangle is kept inside the viewport.
- Selection lists advance the vanilla scroll offset before extracting entries. The scrollbar and list hit tests read this same offset. Highlights use the existing row scissor and enter before the row contents.
- Text field focus blends the original border sprites. Caret opacity softens at the start and end of the vanilla visible blink phase. The composing text path keeps its original caret.
- Selected menus offset eligible button and slider extraction by up to a few GUI pixels on arrival. The low-opacity scrim is submitted before deferred tooltips and subtitles.
- HUD effects are local to the original HUD extraction passes. The selected frame remains over the actual slot. The experience fill uses the original background and clamped sprite width. Health and hunger keep their vanilla counts and thresholds.
