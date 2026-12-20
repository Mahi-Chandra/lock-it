---
name: "Lock It — Material You Design System"
description: "Playful, rounded Material Design 3 (Material You) system for Lock It, featuring wallpaper-derived dynamic lavender-violet tonal palettes across Light, Dark, and pure-black AMOLED modes."
---

## Overview

Lock It is a local-only Android app lock utility built around a playful 3D mascot and strict **Material Design 3 (Material You)** principles. The interface pairs soft tonal surface containers and oversized rounded geometry (`28px+` corners, pill-shaped buttons and chips) with bold, friendly display typography. Hierarchy relies on tonal elevation steps and generous whitespace rather than drop shadows or decorative borders.

## Colors

Dynamic color roles are derived from the mascot's lavender-violet wallpaper seed (`#7C5DFA`). Semantic roles adapt across **Light**, **Dark**, and **AMOLED** (`#000000` pure black) modes while preserving WCAG AA contrast (`>= 4.5:1` for text, `>= 3:1` for UI components).

- **Light & Dark Roles:** Full M3 `primary`, `secondary`, `tertiary`, `error`, `surface`, and `surface-container-*` tiers.
- **AMOLED Roles:** Pure black `#000000` base surface paired with deep violet-tinted containers and high-contrast `dark-*` accent tokens.

```yaml
colors:
  amoled-surface: "#000000"
  amoled-surface-container-low: "#0B0A10"
  amoled-surface-container: "#14121C"
  amoled-surface-container-high: "#1E1B28"
  amoled-surface-container-highest: "#282434"
  amoled-on-surface: "#E6E0ED"
  amoled-on-surface-variant: "#C9C4D7"
  amoled-outline: "#938EA1"
  amoled-outline-variant: "#383444"
  amoled-primary: "#CABEFF"
  amoled-on-primary: "#32009A"
  amoled-primary-container: "#481BC6"
  amoled-on-primary-container: "#E6DEFF"
  amoled-secondary-container: "#322567"
  amoled-on-secondary-container: "#E6DEFF"
  amoled-tertiary-container: "#4C2700"
  amoled-on-tertiary-container: "#FFDCC2"
  amoled-error: "#FFB4AB"
  amoled-on-error: "#690005"
  amoled-error-container: "#93000A"
  amoled-on-error-container: "#FFDAD6"
  light:
    primary: "#5E3BDB"
    on-primary: "#FFFFFF"
    primary-container: "#7858F5"
    on-primary-container: "#FFFBFF"
    secondary: "#615599"
    on-secondary: "#FFFFFF"
    secondary-container: "#BFB2FD"
    on-secondary-container: "#4D4184"
    tertiary: "#8C4C00"
    on-tertiary: "#FFFFFF"
    tertiary-container: "#B06000"
    on-tertiary-container: "#FFFBFF"
    error: "#BA1A1A"
    on-error: "#FFFFFF"
    error-container: "#FFDAD6"
    on-error-container: "#93000A"
    background: "#FDF8FF"
    on-background: "#1C1A24"
    surface: "#FDF8FF"
    surface-dim: "#DDD8E5"
    surface-bright: "#FDF8FF"
    surface-container-lowest: "#FFFFFF"
    surface-container-low: "#F7F1FF"
    surface-container: "#F1EBF9"
    surface-container-high: "#EBE6F3"
    surface-container-highest: "#E6E0ED"
    on-surface: "#1C1A24"
    surface-variant: "#E6DFF4"
    on-surface-variant: "#484555"
    outline: "#797586"
    outline-variant: "#C9C4D7"
    inverse-surface: "#312F39"
    inverse-on-surface: "#F4EEFC"
    inverse-primary: "#CABEFF"
  dark:
    primary: "#CABEFF"
    on-primary: "#32009A"
    primary-container: "#947DFF"
    on-primary-container: "#0A0032"
    secondary: "#CABEFF"
    on-secondary: "#322567"
    secondary-container: "#4B3F82"
    on-secondary-container: "#BCAEFA"
    tertiary: "#FFB77B"
    on-tertiary: "#4C2700"
    tertiary-container: "#D37B20"
    on-tertiary-container: "#150700"
    error: "#FFB4AB"
    on-error: "#690005"
    error-container: "#93000A"
    on-error-container: "#FFDAD6"
    background: "#14121B"
    on-background: "#E6E0ED"
    surface: "#14121B"
    surface-dim: "#14121B"
    surface-bright: "#3A3842"
    surface-container-lowest: "#0F0D16"
    surface-container-low: "#1C1A24"
    surface-container: "#201E28"
    surface-container-high: "#2B2932"
    surface-container-highest: "#36333D"
    on-surface: "#E6E0ED"
    surface-variant: "#484555"
    on-surface-variant: "#C9C4D7"
    outline: "#938EA1"
    outline-variant: "#484555"
    inverse-surface: "#E6E0ED"
    inverse-on-surface: "#312F39"
    inverse-primary: "#613EDE"
```

## Typography

Expressive M3 type scale pairing **Nunito** (rounded geometric sans for bold Display, Headline, Title, and Label roles) with **Commissioner** (clean humanist sans for Body copy) and **Source Code Pro** for timing/code metadata. Every level above `32px` provides a `-mobile` counterpart.

Icons: Material Symbols Rounded

```yaml
typography:
  display-lg:
    fontFamily: "Nunito"
    fontSize: 44px
    fontWeight: 800
    lineHeight: 50px
    letterSpacing: -0.5px
  display-lg-mobile:
    fontFamily: "Nunito"
    fontSize: 32px
    fontWeight: 800
    lineHeight: 38px
    letterSpacing: -0.25px
  display-sm:
    fontFamily: "Nunito"
    fontSize: 36px
    fontWeight: 800
    lineHeight: 42px
    letterSpacing: -0.25px
  display-sm-mobile:
    fontFamily: "Nunito"
    fontSize: 28px
    fontWeight: 800
    lineHeight: 34px
    letterSpacing: -0.2px
  headline-lg:
    fontFamily: "Nunito"
    fontSize: 32px
    fontWeight: 800
    lineHeight: 38px
    letterSpacing: -0.2px
  headline-md:
    fontFamily: "Nunito"
    fontSize: 26px
    fontWeight: 800
    lineHeight: 32px
    letterSpacing: -0.1px
  headline-sm:
    fontFamily: "Nunito"
    fontSize: 22px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: 0px
  title-lg:
    fontFamily: "Nunito"
    fontSize: 20px
    fontWeight: 700
    lineHeight: 26px
    letterSpacing: 0px
  title-md:
    fontFamily: "Nunito"
    fontSize: 16px
    fontWeight: 700
    lineHeight: 24px
    letterSpacing: 0.1px
  title-sm:
    fontFamily: "Nunito"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.1px
  body-lg:
    fontFamily: "Commissioner"
    fontSize: 16px
    fontWeight: 400
    lineHeight: 24px
    letterSpacing: 0.15px
  body-md:
    fontFamily: "Commissioner"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 20px
    letterSpacing: 0.25px
  body-sm:
    fontFamily: "Commissioner"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 16px
    letterSpacing: 0.4px
  label-lg:
    fontFamily: "Nunito"
    fontSize: 14px
    fontWeight: 700
    lineHeight: 20px
    letterSpacing: 0.1px
  label-md:
    fontFamily: "Nunito"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.3px
  label-sm:
    fontFamily: "Nunito"
    fontSize: 12px
    fontWeight: 700
    lineHeight: 16px
    letterSpacing: 0.4px
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 12px
    fontWeight: 600
    lineHeight: 16px
    letterSpacing: 0px
```

## Layout & Spacing

Mobile-first portrait Android layout (`412x915`) using a 4-column fluid grid with `16px` gutters and `20px` outer page margins. All interactive controls meet a strict `48px` (`48dp`) minimum touch target height/width.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-md: 12px
  gutter-lg: 16px
  gutter-xl: 24px
  section: 32px
  page-margin: 20px
  touch-target: 48px
```

## Elevation & Depth

Strictly **tonal surface layering** following Material Design 3—no drop shadows on cards, buttons, or sheets. Depth is communicated by stepping from `surface` -> `surface-container-low` -> `surface-container` -> `surface-container-high` -> `surface-container-highest`. Modal sheets and navigation drawers use `surface-container-low` over a `scrim` backdrop.

## Shapes

Playful, oversized rounded geometry: `28px` (`28dp`) on cards, modal sheets, and navigation drawers; `32px` on hero mascot containers; `9999px` pill shapes on all buttons, chips, and active navigation drawer indicators.

```yaml
rounded:
  sm: 12px
  DEFAULT: 20px
  md: 24px
  lg: 28px
  xl: 32px
  full: 9999px
```

## Motion & Micro-interaction

Snappy, spring-inspired M3 easing for state transitions and mascot idle loops. All animations use `transform` and `opacity` only.

```yaml
motion:
  state-change:
    duration: 150ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
  surface-enter:
    duration: 300ms
    delay: 0ms
    timingFunction: cubic-bezier(0.05, 0.7, 0.1, 1)
  surface-exit:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.3, 0, 0.8, 0.15)
```

## Voice & Content Strategy

Warm, reassuring, and plain-spoken. Sentence case across all headlines, buttons, and drawer items. Copy emphasizes local-only privacy without technical jargon ("Your apps are protected", "12 apps locked", "Pause protection", "Fix now"). Action labels use clear verbs ("Get started", "Resume", "Fix now").

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
- **Chip** → `@components/chip.html` — `chip-action`, `chip-input`, `chip-with-icon`
- **Drawer** → `@components/drawer.html` — `drawer-left`
- **Modal** → `@components/modal.html` — `modal-standard`, `modal-alert`, `modal-drawer`
