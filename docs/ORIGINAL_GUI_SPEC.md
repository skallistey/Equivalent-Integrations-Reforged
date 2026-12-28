# Original machine and Conjuration Assembler visual specification

This port must retain the original Equivalent Integrations artwork and screen composition. This document records the upstream 1.12.2 reference so the 1.18.2 implementation does not drift into a redesign. Reference revision for all imported artwork: `293060099e961467eeda2db84e3f55a2bacfe972`.

## Upstream references

- Repository: https://github.com/pkmnfrk/equivalentintegrations
- Reference revision: 293060099e961467eeda2db84e3f55a2bacfe972
- GUI implementation: `src/main/java/com/mike_caron/equivalentintegrations/block/transmutation_chamber/TransmutationChamberContainerGui.java`
- Chamber GUI: `src/main/resources/assets/equivalentintegrations/textures/gui/transmutation_chamber_gui.png`
- Disassembler GUI: `src/main/resources/assets/equivalentintegrations/textures/gui/transmutation_disassembler_gui.png`
- Chamber block model: `src/main/resources/assets/equivalentintegrations/models/block/transmutation_chamber.json`
- Disassembler block model: `src/main/resources/assets/equivalentintegrations/models/block/transmutation_disassembler.json`

## Screen contract

- Both screens use an exact logical size of **182 × 154** pixels.
- Chamber and Disassembler use **different background textures**. Do not render one shared/placeholder background.
- The title begins at GUI-relative coordinate **(8, 6)** and uses the vanilla dark text color **0x404040**.
- The two machine restriction indicators are drawn from the texture's secondary UV area:
  - NBT restriction: destination **(148, 21)**, source **(182, 0)**, size **18 × 18**.
  - Damaged-item restriction: destination **(148, 41)**, source **(182, 20)**, size **18 × 18**.
- The indicator hit regions are exactly 18 × 18 at those positions and toggle the corresponding server-side setting.
- Hovering either indicator displays its localized explanation.
- The Chamber's Efficiency Catalyst tooltip is gold and reports the original stack-count efficiency threshold; 4 or more catalysts display the localized infinite/max label.
- The Disassembler is import-only and has no Efficiency Catalyst slot. Its own background and title must remain distinct.

## 1.18.2 implementation requirements

- **Integrated:** the original Chamber and Disassembler GUI PNGs, their dedicated side textures, Chamber active/inactive top textures, and the original Alchemical Algorithms, Efficiency Catalyst, and Soulbound Talisman item icons have been copied byte-for-byte from the upstream reference revision into this project. Preserve the upstream MMPL license and source-distribution obligations.
- Adapt only rendering/API mechanics for 1.18.2 (the current 1.18.2 screen uses `PoseStack`), not the art, layout, colors, hitboxes, or logical screen size.
- Keep screen-local coordinates independent from window scaling; let Minecraft scale the 182 × 154 GUI naturally.
- Keep all displayed strings localized in English, Russian, and Ukrainian.
- Do not replace missing art with generated gradients, colored rectangles, or generic vanilla backgrounds.
- Validate the rendered screens in a client run at multiple GUI scales, and verify both indicators and item tooltips.

## Block artwork

The original block models use a top texture plus dedicated side textures. **Integrated:** modern 1.18.2 block models and `lit=false` / `lit=true` blockstate variants now preserve the distinct Chamber and Disassembler side artwork and the original inactive/active top textures. The block item models use the inactive machine model, matching the upstream inventory appearance.

## Generator

- Original GUI: `textures/gui/transmutation_generator_gui.png`, logical size **182 × 154**.
- Original generator front textures: `textures/blocks/transmutation_generator_front.png` (idle) and `transmutation_generator_front_a.png` (enabled).
- The block uses the original Chamber side texture and the original inactive/active Chamber top textures, matching the upstream block model.
- Talisman and catalyst slots: **(29, 27)** and **(61, 27)**.
- Player inventory starts at **(11, 71)**; hotbar y-coordinate **129**.
- Power controls occupy **(83, 25)**, **(118, 25)**, and **(143, 25)**. The central power button uses the original on/off glyphs from the GUI texture at source UV **(192, 0)** / **(192, 16)**.
- The power step modifiers are Shift ×10, Ctrl ×5, and Alt ÷2. Power changes and enable/disable actions are server-authoritative.

## Conjuration Assembler

- Original GUI: `textures/gui/conjuration_assembler_gui.png`, logical size **182 × 154**.
- Filter ghost slot: **(83, 32)**. Player inventory and hotbar use the same **(11, 71)** / **(11, 129)** arrangement as the other original screens.
- The original 16-colour palette is retained with its upstream display remap and source UV states. Each colour button is **12 × 12**; normal, hover, and selected states are drawn from the original GUI texture.
- The original 16 colour-specific animated frame textures (`conjuration_assembler_0.png` through `_15.png`) and the original active frame (`conjuration_assembler_active.png`) are imported byte-for-byte with their 2-tick animation metadata.
- Item model overrides use the stack's colour/active custom model data to select the matching original frame. The default colour matches the upstream default (colour 9).
- Right-clicking the filter slot clears the ghost filter, preserving the original interaction rather than adding a redesigned clear button.

## Resource parity status

- **Integrated:** all original GUI PNGs, original Generator front-state textures, all 16 animated Assembler colour frames, the Assembler active frame, and the original Assembler item icon.
- **Integrated:** 1.18.2 block/item models and blockstate variants for the Generator, plus 16-colour and active item-model variants for the Assembler.
- **Integrated:** Generator and Assembler screens now use original backgrounds, dimensions, slot positions, and controls.
- **Still required:** launch the 1.18.2 client and visually inspect all four screens, model rotations, block states, and animation at multiple GUI scales. A successful CI build alone is not a substitute for this runtime check.
