---
name: "RGB VIBE CLI — Cyber-Executive Dark"
description: "High-contrast obsidian and electric-violet dark mode design system for the RGB VIBE CLI Android application."
---

## Overview

RGB VIBE CLI embodies a **dark cyber-executive** aesthetic built for precision, speed, and low-glare mobile legibility. Deep obsidian and charcoal surfaces (`#06070A` and `#0E1017`) eliminate harsh contrast halation while subtle hairline borders define structural cards without visual clutter. Electric violet (`#9333EA` / `#A855F7`) anchors primary intent and AI interpretation actions, while semantic emerald, amber, and red indicators communicate execution state and Shizuku privilege levels at a glance.

## Colors

The palette pairs near-black obsidian grounds with layered charcoal containers, crisp silver-white typography, and electric violet accents. Status hues are strictly reserved for Shizuku state, command risk classification, and console feedback.

- **Primary (`#9333EA`):** Electric violet for primary action buttons ("Interpretar", "Ejecutar") and active focus rings.
- **Primary Accent (`#A855F7`):** Brighter violet for interactive highlights, icons, and subtle focus borders.
- **Surfaces (`#06070A` → `#0E1017` → `#161923`):** Obsidian canvas stepping up to charcoal cards and elevated console wells.
- **Semantic Status:** Emerald (`#10B981`), Amber (`#F59E0B`), and Red (`#EF4444`) paired with deep tinted containers for high-contrast pill badges.

```yaml
colors:
  primary: "#9333EA"
  on-primary: "#FFFFFF"
  primary-accent: "#A855F7"
  primary-container: "#24103B"
  on-primary-container: "#E9D5FF"
  surface: "#06070A"
  surface-container-low: "#0B0D13"
  surface-container: "#0E1017"
  surface-container-high: "#161923"
  surface-container-highest: "#1E2230"
  on-surface: "#F3F4F6"
  on-surface-variant: "#9CA3AF"
  on-surface-muted: "#6B7280"
  outline: "#272C3D"
  outline-variant: "#1A1E2B"
  status-active: "#10B981"
  status-active-container: "#06281E"
  on-status-active-container: "#6EE7B7"
  status-warning: "#F59E0B"
  status-warning-container: "#2B1E05"
  on-status-warning-container: "#FCD34D"
  status-danger: "#EF4444"
  status-danger-container: "#2D0E12"
  on-status-danger-container: "#FCA5A5"
  status-network: "#38BDF8"
  status-network-container: "#082436"
  on-status-network-container: "#7DD3FC"
```

## Typography

A technical three-font pairing balances geometric authority in headings, clean legibility in mobile body copy, and crisp alignment in CLI commands and console output:

- **Headline:** `Wix Madefor Display` — geometric, compact, and authoritative for the app title and section headers.
- **Body:** `Instrument Sans` — neo-grotesque clarity for natural-language prompts, summaries, and action labels.
- **Mono:** `Source Code Pro` — crisp monospace for translated CLI commands, argument chips, and `stdout`/`stderr` console logs.

```yaml
typography:
  headline-lg:
    fontFamily: "Wix Madefor Display"
    fontSize: 22px
    fontWeight: 700
    lineHeight: 28px
    letterSpacing: -0.02em
  headline-md:
    fontFamily: "Wix Madefor Display"
    fontSize: 16px
    fontWeight: 600
    lineHeight: 22px
    letterSpacing: -0.01em
  title-sm:
    fontFamily: "Instrument Sans"
    fontSize: 13px
    fontWeight: 600
    lineHeight: 18px
    letterSpacing: 0.02em
  body-md:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 400
    lineHeight: 22px
    letterSpacing: 0em
  body-sm:
    fontFamily: "Instrument Sans"
    fontSize: 12px
    fontWeight: 400
    lineHeight: 18px
    letterSpacing: 0.01em
  label-lg:
    fontFamily: "Instrument Sans"
    fontSize: 14px
    fontWeight: 600
    lineHeight: 20px
    letterSpacing: 0.01em
  label-sm:
    fontFamily: "Instrument Sans"
    fontSize: 11px
    fontWeight: 600
    lineHeight: 14px
    letterSpacing: 0.06em
  mono-md:
    fontFamily: "Source Code Pro"
    fontSize: 13px
    fontWeight: 500
    lineHeight: 20px
    letterSpacing: 0em
  mono-sm:
    fontFamily: "Source Code Pro"
    fontSize: 11px
    fontWeight: 400
    lineHeight: 17px
    letterSpacing: 0em
```

## Layout & Spacing

The Android mobile layout follows a **single-column fluid grid** (`390px` mobile viewport) with `16px` horizontal page padding and a consistent `16px` vertical rhythm between primary cards. Inner card padding is `16px` (`gutter-md`), with `8px` (`gutter-sm`) and `12px` (`gutter-12`) for compact chip rows and button groups.

```yaml
spacing:
  gutter-xs: 4px
  gutter-sm: 8px
  gutter-12: 12px
  gutter-md: 16px
  gutter-lg: 24px
  gutter-xl: 32px
```

## Elevation & Depth

Hierarchy relies on **tonal surface stepping** (`#06070A` → `#0E1017` → `#161923`) paired with **1px low-contrast hairline borders** (`outline: #272C3D` and `outline-variant: #1A1E2B`). Drop shadows are avoided in favor of crisp border definition and subtle electric-violet focus rings (`primary-accent`) on active inputs.

## Shapes

Cards use a crisp `12px` (`md`) radius, inner console wells and inputs step down to `8px` (`DEFAULT`), and status/argument pills use `full` (`9999px`) or `6px` (`sm`) for monospace argument chips.

```yaml
rounded:
  sm: 6px
  DEFAULT: 8px
  md: 12px
  lg: 16px
  full: 9999px
```

## Motion & Micro-interaction

Interactions are immediate and mechanical. Button presses and pill toggles respond within `100ms`, while the console accordion expands smoothly over `200ms` without layout jitter.

```yaml
motion:
  state-change:
    duration: 100ms
    delay: 0ms
    timingFunction: ease-out
  surface-enter:
    duration: 200ms
    delay: 0ms
    timingFunction: cubic-bezier(0.2, 0, 0, 1)
```

## Voice & Content Strategy

Copy is written in crisp, technical Spanish matching the user's Android CLI workflow. Action buttons use direct infinitive verbs ("Interpretar", "Ejecutar", "Cancelar"). Risk badges and Shizuku status pills use uppercase technical labels ("SHIZUKU: ACTIVE", "LECTURA", "RED", "ESCRITURA", "PRIVILEGIADO / SHIZUKU"). The footer carries the discreet uppercase attribution "POWERED BY THE VAN CARTIER AUTHORITY".

## Components

Component implementations live as individual HTML sticker sheet files in
`components/`. Each file contains the canonical, styled HTML components with
`<!-- COMPONENT: name -->` comment markers. Read each file before use.

- **Accordion** → `@components/accordion.html` — `accordion-single`, `accordion-group`
- **Badge** → `@components/badge.html` — `badge-numeric`, `badge-dot`
- **Button** → `@components/button.html` — `button-primary`, `button-icon`, `button-with-icon`
- **Card** → `@components/card.html` — `card-elevated`, `card-action`, `card-interactive`, `card-interactive-2`
