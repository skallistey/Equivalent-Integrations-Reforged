# Original Chamber and Disassembler visual specification

This port must retain the original Equivalent Integrations artwork and screen composition. This document records the upstream 1.12.2 reference so the 1.18.2 implementation does not drift into a redesign.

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

- Use the original PNG artwork byte-for-byte where licensing and packaging permit; preserve the upstream MMPL license and source-distribution obligations.
- Adapt only rendering/API mechanics (for example, 1.18.2 `GuiGraphics`), not the art, layout, colors, hitboxes, or logical screen size.
- Keep screen-local coordinates independent from window scaling; let Minecraft scale the 182 × 154 GUI naturally.
- Keep all displayed strings localized in English, Russian, and Ukrainian.
- Do not replace missing art with generated gradients, colored rectangles, or generic vanilla backgrounds.
- Validate the rendered screens in a client run at multiple GUI scales, and verify both indicators and item tooltips.

## Block artwork

The original block models use a top texture plus dedicated side textures. Preserve the different Chamber and Disassembler side artwork and the Chamber's top-state variants; convert the old Forge blockstate/model declarations to 1.18.2 JSON blockstates/models without flattening the texture distinctions.
