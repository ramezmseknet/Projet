# input

## Purpose
Input actions and keybinding configuration.

## Files
- `Action.java` — Enum of in-game actions
- `DefaultInputBindings.java` — Built-in default key mapping
- `InputBindings.java` — Interface for binding lookups
- `JsonInputBindings.java` — Loads bindings from `config/keybindings.json`

## Fit in the System
Used by `GameScreen` to interpret player input.
