# Pixel Bubble Clock Widget — Animation Specification

## Product decision
Add a new 4×2 Pixel-inspired Bubble Clock + Weather widget to One UI Concepts. Keep the existing Weather, Tasks, and Spending widgets unchanged.

## Visual direction
- Use the approved middle-left blue bubble concept: pale sky-blue organic cloud/blob foreground, two offset blue bubble layers, soft shadow, dark navy typography.
- Content: live local time, date, partly-cloudy icon, and temperature.
- Preserve the existing adaptive day/night theme approach; colours must remain readable in both themes.
- 4×2 home-screen footprint; scale content proportionally for supported host sizes.

## Desired interaction
1. Expanded/default: full bubble with weather, time, and date.
2. Compact: same bubble scaled down to approximately 58–62% of its expanded visual footprint; retain time and weather icon, reduce secondary detail only if needed.
3. Unlock return: transition from compact to expanded with a restrained spring/bounce (single overshoot, no repeated pulsing).
4. Keep the widget static and battery-efficient while the launcher is not visible.

## Android implementation constraints
- Current project uses Jetpack Glance 1.1.1. Glance produces host-rendered RemoteViews; it is not a continuously running Compose surface. Do not implement an infinite animation loop or a foreground service solely to animate this widget.
- Implement compact and expanded render states as separate Glance content variants (or native RemoteViews layouts if Glance cannot reliably express the required visual state).
- Use an app-owned state store for the last requested presentation state. Update only the instances of this widget.
- ACTION_SCREEN_OFF and ACTION_SCREEN_ON are protected broadcasts that cannot be received through manifest-declared receivers; they require a dynamically registered receiver. Do not promise that these events will always be observed if the app process is not alive.
- ACTION_USER_PRESENT is sent after the keyguard is gone. Use it as an unlock signal where the receiver lifecycle permits, then request the expanded widget state.
- On launcher re-entry or widget refresh, reconcile to the expanded/default state so the widget cannot remain stuck in compact mode.
- Treat any animation between RemoteViews updates as launcher/host-controlled and best-effort. Never claim frame-perfect animation on Samsung One UI.
- Do not add a persistent foreground service or request broad background permissions just for this effect.

## Recommended behaviour for first implementation
- Normal home-screen state: expanded.
- On a reliably observed lock/screen-off event: store compact state and request a widget update if appropriate.
- On ACTION_USER_PRESENT: request expanded state; let the host animate the replacement if supported.
- If the lock event was missed, render expanded on the next safe refresh rather than leaving a stale compact widget.
- If One UI does not animate the replacement, retain the two-state visual design and use a short cross-fade/scale only in an app preview/configuration screen, not by pretending the home-screen widget supports it.

## Acceptance tests
- Widget adds successfully at 4×2 on Samsung One UI.
- No “Can't show content” placeholder on add, resize, refresh, theme change, or reboot.
- Expanded and compact states both render with correct clipping, typography, and colour contrast.
- Time/date remain correct after timezone or date changes.
- Weather values are clearly marked as demo until a real weather source is connected.
- Lock/unlock events do not start a persistent service, cause repeated updates, or drain battery.
- If event delivery is missed, the next launcher refresh recovers to expanded state.

## Important validation note
The repository previously had a Glance runtime rendering issue on Samsung Launcher (“Can't show content”). Resolve and regression-test the existing host/rendering issue before treating the new widget as production-ready. A successful Gradle build alone is not sufficient; test on the user's Samsung device and launcher.
