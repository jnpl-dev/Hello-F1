# Design spec
Preview: context/design/preview.html (open in a browser, needs internet for the font).

## Font
Exo 2 (SIL Open Font License), Regular 400 and Bold 700.
Never use the official Formula1 font or logos.

## Themes (build A first; B and C are experiments)
| Token | A Night | B Paper | C Carbon |
|---|---|---|---|
| background | #15151E | #F7F7F5 | #0B0D0E |
| text | #FFFFFF | #15151E | #F2F2F2 |
| muted | #A0A0AD | #62626E | #8C9396 |
| accent | #FF3B30 | #C8102E | #C6F432 |
Light mode uses B; dark mode uses A unless the user picks C.

## Type and spacing (sp / pt)
Session name 18 bold, countdown 28 bold, rows 13 regular, labels 11 muted.
Padding 12, row gap 4, 3dp accent bar beside the title.

## Sizes
- Small (2x2): next session, countdown, local time
- Medium (4x2): the above plus weekend sessions
- Large (4x4): adds driver and team top 5

## Experiment rules
Change one thing at a time, screenshot it, and ask the user before keeping it.
