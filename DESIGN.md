# Design - Crimson & Ash (Mobile)

Design contract for Video Plucker Bloody Mobile. Source of truth for tokens is `src/theme.blood`. This document describes the same values in human-readable form.

## Direction

Crimson & Ash: ash-black / oxblood surfaces, arterial crimson identity, ember-lit active transfers. Status is communicated by word and colour together.

## Color tokens

### Dark (Ash)

| Token | Hex | Role |
|---|---|---|
| bg | `#0B0809` | App background |
| surface | `#171012` | Cards / hero surface |
| raised | `#221619` | Inputs / raised surfaces |
| border | `#3A262B` | 1px borders |
| ink | `#F9F3F1` | Primary text |
| subtle | `#C7B3B5` | Secondary text |
| muted | `#9B8488` | Tertiary/meta text |
| primary (crimson) | `#E11D48` | Brand / primary action |
| accent (ember) | `#FF6A3D` | Live transfers / accent |
| warn (amber) | `#F5B23A` | Queued |
| ok (jade) | `#2FD08A` | Done |
| bad (rose) | `#FF5C7A` | Failed |
| soft | `#431520` | Tinted crimson surface |
| on-crimson | `#FFF7F6` | Text on crimson |

### Light (Porcelain)

| Token | Hex | Role |
|---|---|---|
| bg | `#FBF7F5` | App background |
| surface | `#FFFFFF` | Cards / hero surface |
| raised | `#F0E3E1` | Inputs / raised surfaces |
| border | `#DFCBCA` | 1px borders |
| ink | `#1C1012` | Primary text |
| subtle | `#573F44` | Secondary text |
| muted | `#735B60` | Tertiary/meta text |
| primary (crimson) | `#C41236` | Brand / primary action |
| accent (ember) | `#C2471B` | Live transfers / accent |
| warn (amber) | `#9A6308` | Queued |
| ok (jade) | `#126B49` | Done |
| bad (rose) | `#B3173C` | Failed |
| soft | `#FBE1E6` | Tinted crimson surface |
| on-crimson | `#FFF7F6` | Text on crimson |

## Typography

- Headline: 26, bold, line height 32, letter spacing -0.6 (negative tracking).
- Heading: 17, semibold, line height 22.
- Body: 14, line height 20.
- Meta/label: 12, semibold, letter spacing 0.6 for labels; 12 tabular for numeric/meta values.

## Components

- Cards: radius 22, 1px border, padding 16, gap 10, soft shadow (y 8, blur 22).
- Buttons (primary): radius 16, padding-y 16, 16 semibold, press scale 0.97.
- Ghost buttons: radius 12, 14 semibold, press opacity 0.6.
- Pills: full radius (999), padding x 12 / y 4.
- Fields: height 54, radius 16, 1px border, 16 text.
- Hero card: radius 26, padding 20, gap 14. Crimson-to-ember gradient allowed via `background` + `gradient_to`.

## Motion

- Bouncy spring on the pluck action / primary interaction.
- Respect reduced motion: disable non-essential motion when the platform requests it.

## Accessibility and contrast

- Body text contrast >= 4.5:1 against its background.
- Status is never colour-only; always pair a status word/label with the status colour.
- Touch targets keep comfortable padding (buttons/pills/rows).
