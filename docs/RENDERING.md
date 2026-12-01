# GUI extraction

Minecraft 26.3 submits GUI render state through `GuiGraphicsExtractor` and later consumes it through the GUI renderer. Vanilla submitters copy relevant pose and scissor state into their render entries. Local effects push the 2D matrix, extract the relevant element, and pop in a `finally` block.

Buttons transform their visual extraction after vanilla hover computation. The standard background is the insertion point for shine, so vanilla labels and icons can follow it. Slider transformations are scoped to the handle's sprite submission.

Container rendering sets the vanilla hovered slot before drawing the back highlight, slots, and front highlight. jUIce uses the same packed sprites in their original passes. Item-atlas submissions use the local transformed pose while count and cooldown decorations retain their slot anchors. Durability modifies only the foreground width read by the vanilla item bar for tracked items. Durability uses whole GUI pixels and keeps vanilla visibility and color.

The carried item's vanilla stratum is preserved. Its position follows the cursor, and only the model scales around its center. Quick craft previews keep their regular item and decoration extraction. The client uses existing render pipelines and issues no backend-specific state changes.
