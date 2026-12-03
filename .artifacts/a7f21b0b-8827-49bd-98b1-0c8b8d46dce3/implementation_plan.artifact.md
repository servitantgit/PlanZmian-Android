# Fix Widget Font Color Serialization

The goal is to ensure that widget text remains pure white (#FFFFFF) and isn't overridden by system themes (like Samsung's `onSurface` grey). The current implementation uses reflection and anonymous objects for `ColorProvider`, which causes serialization issues in `RemoteViews`.

## Proposed Changes

### Widget Utilities

#### [MODIFY] [WidgetUtils.kt](file:///C:/Users/user/Documents/Git/Grafik-kotlin/app/src/main/java/com/grafik/widget/WidgetUtils.kt)
- Update imports to use `androidx.glance.color.ColorProvider` instead of `androidx.glance.unit.ColorProvider`.
- Redefine `WhiteProvider` and `BlueProvider` using the standard `ColorProvider(day, night)` constructor.
- Remove the reflection-based `createColorProvider` logic as it's no longer needed and causes issues.

## Verification Plan

### Automated Tests
- Run a build to ensure no type mismatches between `androidx.glance.color.ColorProvider` and Glance components (Text, TextStyle).
- Verify with `analyze_file` that the modified `WidgetUtils.kt` is syntactically correct.

### Manual Verification
- Deploy the widget to a device (especially Samsung if available) and check if the text is pure white.
- Change system theme (Dark/Light) and verify that text remains white as intended.
