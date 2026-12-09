# Experimental appearance and notification patches (Agent 7)

Target: Albert Heijn 9.50.0, com.icemobile.albertheijn, version code 1808940890, min SDK 32. This is a partial implementation, not a complete AMOLED or notification-suppression solution. Both new Morphe patches default to disabled and are independent of each other and of every existing privacy patch. Apply only to the matching XAPK. No runtime dependencies, additional permissions, network operations, tracker toggles or changes to existing privacy patches are introduced.

## Static APK evidence

Inspected the user-supplied XAPK locally by parsing ZIP entries, binary AndroidManifest.xml, resources.arsc, DEX tables and Dalvik instructions, and searching strings in the ARM64 Dart AOT library. The base APK SHA-256 is `813f5adec2c82b12296538b66c3674a4c2f5787abda6642c9a2bf0e9d6133587`; ARM64 split SHA-256 `74ad1b797d1af75739387a3888c8af8f586d63839c887a0bc4dd87a0082324c6`. Manifest independently confirmed version code 0x6bd23f5a and version name 9.50.0. The XAPK contains the base, ARM64 and mdpi splits. No APK bytes are committed.

### Appearance

- classes4.dex: `Ldz0;` enum contains Light, LightHighContrast, Dark, System. classes2.dex: `Lwo5;` contains Light, LightHighContrast, Dark. `Lj210;->l(Ldz0;Lhde;)Lwo5;` maps the app theme into the native Compose theme.
- classes2.dex: `Ln210;->d(Ldz0;Landroid/content/res/Configuration;)I` chooses `Le10;` on the dark branch, `Ls10;` for light, `Lt10;` for high contrast. Calls `Lcp5;->u()J` then converts the packed color to Android ARGB. `Ln210;->g(Ldz0;Landroid/content/res/Configuration;)Z` handles the system uiMode. Native callers of the background getter are widespread (including bottom bar and toolbar code).
- classes2.dex: `Le10;->u()J`, access flags 17, 3 registers, 3 code units: sget-wide v0, Le10;->p:J; return-wide v0. The initializer assigns field p using the original ARGB 0xff181b1e. Patch replaces only the getter result with 0xff000000 through the app's own `Lwx10;->f(J)J` (flags 25, 3 registers, 8 code units). Existing dark surface colors and light palettes are untouched.
- Native resources inspected separately: application theme `Theme.Appie` (0x7f140412), cold-start style `Theme.Appie.ColdStart` (0x7f140415), scanner style `Theme.Appie.Scanner` (0x7f14041e). The default XML colors `pantry_background_primary_default` (0x7f06044f, white), `pantry_background_secondary_default` (0x7f060450, #f3f6f8), `pantry_background_tertiary_default` (0x7f060451, #e6e9ed), and `pantry_foreground_primary_default` (0x7f060454, #26313a) are not globally recolored: this risks breaking light mode, images, barcode and scanner contrast.
- Flutter: ARM64 split contains libapp.so and libflutter.so; base contains flutter_assets and Pantry fonts/logos. AOT strings include AhDarkThemeData, ThemeModeRepository, ThemeModeEntity, AppThemeModeSettings, theme_mode_settings.versions_v1 and Dart source paths for get/set theme mode. These are not verified executable Dart targets. No Flutter binary modification, channel injection, or claim of Flutter AMOLED coverage.
- WebView: base contains flutter_inappwebview assets, assets/cms/style.css, assets/recipe_print.css and YouTube assets. AOT strings include InAppWebViewSettings and force_dark_strategy.dart. No verified site-specific style bridge. Do not force-dark WebViews or inject blanket CSS/JS: checkout, login and images could be affected.

Selecting the optional build-time patch replaces the existing **native Dark background** with AMOLED black. System follows the existing app's dark/light choice. This does not add a fourth independently selectable runtime mode alongside the existing dark mode. Existing app theme persistence is not changed or independently verified. Status/navigation bars, startup flashes, legacy XML screens, dark cards/dialogs and screen-by-screen coverage are NOT RUN and not guaranteed. No barcode, camera, image, authentication or payment code is changed.

### Notifications

- classes3.dex: `La1z;->a3(Lc2z;Lsx6;)Ljava/lang/Object;`, flags 17, 14 registers, 254 code units, 126 instructions. At code-unit 122 (instruction index 62) loads enum `Li2z;->ShouldShowNewCustomerPushOnboarding:Li2z;`. Coroutine calls at offsets 135/138. Both initial and resumed paths converge at 144; offset 146 calls Boolean.booleanValue, 149 moves result to v13, 150 branches if zero to 155. The next rule at offset 173 is ShouldShowPremiumOnboarding. Patch inserts const/4 v13, 0 at index 75 (before the conditional), preserving the original false/fallback path. No Android permission result is fabricated. This suppresses one verified automatic onboarding eligibility decision; the actual screen outcome is NOT RUN.
- Shared request helper `Ly220;->q(Lxh;)V` (classes2.dex, flags 25, 5 registers, 65 code units) references POST_NOTIFICATIONS and is used by customer service and a Batch enable-subscription action. `Lj820;->j()V` (classes2.dex, flags 17, 3 registers, 28 code units) checks POST_NOTIFICATIONS and is called by checkout and subscription flows. Both are deliberately untouched. So are generic Activity.requestPermissions, AndroidX permission dispatch, permission result callbacks and FCM.
- Resource IDs `push_notification_permission_warning_description` 0x7f130d61, `push_notification_permission_warning_title` 0x7f130d62, `push_onboarding_notification_permission_enable_button` 0x7f130d7f and `push_onboarding_notification_permission_setup_later_button` 0x7f130d84 confirm separate warning and onboarding UX. `Lj510;->g(Lu4q;Lt5q;Lkotlin/jvm/functions/Function0;Lhde;I)V` and `Lz510;->m(Lt5q;Lkotlin/jvm/functions/Function0;Lkotlin/jvm/functions/Function1;Lkotlin/jvm/functions/Function1;Lkotlin/jvm/functions/Function1;Lhde;I)V` also handle topic/category toggles in notification settings. Do not remove these screens to hide warnings.
- Contextual and promotional banners, other reminders, automatic OS permission dialogs outside this onboarding flow and Flutter prompt paths remain unimplemented. Existing notifications, permission state, notification channels and manual Android controls are not directly modified; actual transactional delivery and manual subscription behavior require device testing. Selecting the separate FCM patch may still affect delivery.

## Privacy & Appearance settings investigation

Native profile settings class `Lnl/ah/appie/profile/presentation/screens/settings/ProfileSettingsFragment;` and push settings `Lnl/ah/appie/notifications/settings/PushNotificationSettingsFragment;` are present. AOT contains a separate theme-mode repository. No verified insertion point, lifecycle contract, persistent preference bridge shared with Flutter, or reliable mechanism for runtime inspection of installed build-time patches was established. Therefore no new screen, no fake switches, no new activity or exported component, and no third patch catalogue entry are added. Existing theme selection and manual Android notification settings remain the appropriate controls.

Future implementation should expose only tested runtime controls backed by private local storage, with distinct build-time flags. Installed patch list and bundle version need build-time generated local metadata that is not confused with the available catalogue; Google dependencies must be described accurately (FCM, Maps, Play services and other remaining paths). About can use static repo/issue links and target app version. Avoid new permissions, exported activities and network calls from settings. A separate non-exported local screen is a possible fallback after its entry point and lifecycle are verified.

## Validation

| Check | Result |
| --- | --- |
| XAPK package/version and split inspection | PASS (static) |
| Exact DEX signatures, register counts, code-unit counts, references and branch offsets | PASS (static on original APK) |
| Native XML resource IDs; Flutter and WebView presence | PASS (static) |
| Morphe compilation and catalogue generation | NOT RUN locally; Gradle, dependency cache and network unavailable |
| Patch application and APK installation | NOT RUN |
| Native light/dark/AMOLED render, navigation/status bars, startup, cards/dialogs | NOT RUN |
| Flutter/WebView appearance | NOT RUN; unimplemented |
| Theme persistence and offline settings | NOT RUN |
| New-customer onboarding suppression; other banners/prompts | NOT RUN; other paths unimplemented |
| Existing manual Android notification controls and enabled notification delivery | NOT RUN |
| Login, Bonuskaart, search/products, shopping list, checkout, camera/scanner | NOT RUN |
| Existing privacy-patch combinations, crashes, permissions on installed APK | NOT RUN |
| Screenshots | NOT AVAILABLE |

Agent 2 coordination: inspected the merged readable-Kotlin change (PR #4) and current main; legacy compatibility helpers are private. New plain Kotlin files and a small package-local UI target guard avoid modifying the original compressed/canonical source, generated metadata, utilities, or workflows. No direct agent communication was available. Do not merge until build/catalogue and runtime QA are reviewed. Use the existing project build and catalogue commands and docs/runtime-validation.md; inspect generated catalogue for both entries with default=false.
