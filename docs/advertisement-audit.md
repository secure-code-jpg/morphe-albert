# Advertisement audit — Albert Heijn 9.50.0

## Scope and evidence

This is a bounded static audit of the supplied original APKPure XAPK, not an exhaustive reverse engineering or a runtime comparison. SHA-256: `1f987bbd1bfe102b83fbadd2930543f073854a45a785aeb5e5c4036b91998264`. The archive contains base `com.icemobile.albertheijn.apk`, `config.arm64_v8a.apk` and `config.mdpi.apk`. Binary manifest inspection independently confirmed package `com.icemobile.albertheijn`, versionName 9.50.0, versionCode 1808940890, minSdk 32, targetSdk 36; both splits have the same package/versionCode. No original APK bytes are committed.

Enumerated all APK entries, all five DEX class definitions, method signatures, code-item register and instruction-unit counts; decoded DEX instructions for selected string/method cross-references. Scanned both resource tables and all 15 ARM64 libraries for printable ad-related strings, including Flutter AOT libapp.so and libflutter.so; inspected Flutter asset filenames and AssetManifest.bin. These scans cannot prove absence of obfuscated or dynamically delivered code. No Android execution, server responses, traffic captures, Flutter AOT disassembly, or complete resource-to-renderer dependency graph.

| DEX | Defined classes | Defined methods |
|---|---:|---:|
| classes.dex | 9786 | 50492 |
| classes2.dex | 10124 | 51784 |
| classes3.dex | 12547 | 49600 |
| classes4.dex | 11721 | 50263 |
| classes5.dex | 156 | 1405 |

## Inventory and disposition

| Mechanism | Static evidence | Disposition |
|---|---|---|
| Google AdMob / Mobile Ads | AdMob strings, analytics exposure APIs and manifest com.google.android.gms.ads.AD_MANAGER_APP; zero class definitions in conventional com/google/android/gms/ads/ namespace | Presence of standalone SDK/use not established; no blanket disable |
| Google IMA / PAL | 1,051 com/google/ads/interactivemedia/ classes across DEX 1–3; ad tag, ad break, WebView and video models | Present, playback dependency not established; no SDK removal |
| Blue Billywig | 136 com/bluebillywig/ classes; Playout.getHasAdunits, getAdunits, getAdunitsPreroll; recipe/video activities in manifest | Present; preserve content playback; no SDK patch yet |
| First-party advertisements | GetPersonalizedAdvertisementV2/V3 and GetNonPersonalizedAdvertisementV2/V3; advertisement-only slots and metadata | Two request entry points patched, opt-in |
| Sponsored products | ProductSponsoringFragment.isSponsored, SponsoredProductFragment, SponsoredProductLaneViewData; SearchProductCategoryAdvertisement | Dedicated category ad documents suppressed; ordinary product models preserved |
| Sponsored search results | REPOSITIONED_SPONSORED_PRODUCTS, isSponsoredProduct | Candidate model evidence; independent search-results filter not verified |
| Homepage banners | FlexPageAdBannerModel, advertisement lane/placeholder, pantry_advertisement | Dedicated ad queries targeted; homepage placement/cleanup not verified |
| Product recommendations | SponsoredProductLane, isSponsored field also in RichContentDocument | Mixed content; no blanket filtering or alteration of product flags |
| Full-screen overlays | Blue Billywig ModalActivity, pause-ad models, generic modal/promotion paths | No independently verified intrusive ad overlay |
| Promotional pop-ups | No dedicated safe ad-only popup target established | No patch; preserve safety/service/consent notices |
| Advertising carousels | SponsoredProductLaneViewData, AdvertisementLaneViewData | Category ad data suppressed; carousel layout not tested |
| WebView ads | HtmlAdvertisement strings, WEB_BASED_ADS feature, GraphQL V3 HtmlCard | Dedicated native ad requests suppressed; no generic WebView mutation |
| Video ads | IMA ad tag, preroll and Blue Billywig ad-unit models | Present capability; video playback and callbacks unverified; no patch |
| Server-delivered ads | Four ad GraphQL operations plus separate taxonomy ad document query | Targeted requests skipped; other server placements remain possible |
| Impression telemetry | trackedImpressionCounterURL, viewableImpressionCounterURL, onSponsoredProductLaneImpression | Existing ad worker patch overlaps; no duplicate tracker patch |
| Click telemetry | clickTagURL, onSponsoredProductLaneShowAllClicked, UrlTrackableAdsEventWorker | Existing worker patch overlaps; direct click routes not verified |
| Preloading | Dedicated ad fetch path, player ad-unit models | Targeted requests avoided regardless of trigger; separate background preload path not established |
| Cached ads | pending_ad_trackers, AdTrackersDatabase and DAO; HTML/SDK model strings | Tracker queue exists, creative cache lifecycle not verified; no cache deletion |
| Flutter | libapp.so printable strings isSponsored, SPONSORED, sponsored, Advertisement0; FlexPageContent/BlueBillyWig models | Dart AOT placement paths not traced; no Flutter binary modification |

Native scan: libapp.so, libflutter.so, libandroidx.graphics.path.so, libbar.so, libbdaa.so, libdatastore_shared_counter.so, libembrace-native.so, libimage_processing_util_jni.so, libpdfium.so, libscanditsdk.so, libsdc-barcode.so, libsdc-core.so, libsqliteJni.so, libsurface_util_jni.so, libucrop.so. No other unambiguous ad-related printable strings from these libraries under the scan patterns. Base resources.arsc contains advertisement_label, advertisement_content_description, sponsored_product_action and consent copy; no resource identifiers are patched. No filename hit for sponsor/advertis/admob/ad_banner/adbanner/promo_popup/ad_sdk in the three APKs. Native and resource scanning is not proof that other ad paths are absent.

## Verified targets

All three mutation targets are in classes3.dex (SHA-256 `31cc1da2ec0c0e0abbb7c33f6c4ca19928f6ac7faf5e4b474d2082bd104852b5`). The runtime guards require exact owner, name, parameter and return descriptors, access flags, register count, instruction code-unit count, supporting query names and selected method references. No substring-based ad matching at runtime.

| Owner / method | Parameters | Return | Flags | Registers | Code units |
|---|---|---|---:|---:|---:|
| Lbi10;->s | Lpt;Ljava/util/ArrayList;Ljava/util/LinkedHashMap;ZLsx6; | Ljava/lang/Object; | 17 | 22 | 311 |
| Lbi10;->u | Lpt;Ljava/lang/String;Ljava/util/LinkedHashMap;Ljava/util/ArrayList;ZLsx6; | Ljava/lang/Object; | 17 | 24 | 366 |
| Lgz8;->y | Ljava/lang/Object; | Ljava/lang/Object; | 17 | 9 | 94 |

**Banner query evidence:** Lbi10.s constructs Lxre (V3) and Lsre (V2); Lbi10.u constructs Lxte (V3) and Lste (V2). Query name methods have flags 17, one register, three code units and return exact operation names. The only decoded direct call sites of the two request methods are Leie.y (709, 727 code-unit offsets) and coroutine continuations Ljg8.y / Lkg8.y. Leie.y has an explicit no-slots success branch at offsets 373–410: List.isEmpty, log 'Advertisement request skipped, no slots available', sget-object Lr7b.b, construct Lu1b and return. The patch skips the request using this result shape. V3 can carry HTML cards; V2 carries spotlight cards; scope is these dedicated operations, not every advertisement container.

**Category query evidence:** Lw5q.<init>(String) constructs Lhys at offset 32; Lhys.name returns SearchProductCategoryAdvertisement. Its query returns ContentProductListDocument (products including isSponsored) or ContentRichContentDocument (cardImage). Lgz8.y constructs Lw5q and calls Ll5f.b in both coroutine branches. Lhz8.y starts two taxonomy ad subrequests (offsets 118, 127), maps both via Liz8.a (213, 251), merges lists (259) into Lyzo.d (265). Liz8.a reads Lu1b.a, casts to List and has an empty-list fallback. The category patch returns successful empty ad lists without changing the parallel ordinary category request. Liz8.c separately constructs RichContentDocument, which includes normal product prices, availability, discounts and sponsoring data; it is deliberately untouched. This is not a global sponsored-search filter.

**Return type:** Lu1b is a subclass of Lv1b; its public constructor (Object)V flags 65537, 2 registers, 6 code units assigns its public final Object field a. Lr7b implements java.util.List and has public static final singleton b:Lr7b; clinit flags 65544, 1 register, 8 code units. Both types are verified before injection. Two scratch locals are available in all three methods. Returning success, rather than null or throwing, is intended to follow the original no-ad path and avoid retry-on-error; actual UI/retry behavior is unverified.

## Patch and settings boundaries

Two independently selectable, experimental, default-off rebuild-time patches: Remove advertising banners and Remove sponsored category placements. The latter intentionally uses a narrower name than Remove sponsored products. No additional third-party, popup, preloading or tracking switches: independent safe targets are not established; existing Suppress AH ad tracking worker already covers one ad URL worker and remains Agent 3's scope (tracking audit PR #5). Coordinate additional impression/click targets there rather than duplicate mutations. Request suppression also prevents preloading through those same request methods, but does not justify a separate preload switch.

Agent 7 integration: these are rebuild-time catalogue choices, not runtime toggles. Do not expose a runtime switch unless the runtime hook and persistence are implemented and verified. No settings-page implementation/AMOLED changes in this branch. Preserve all Bonus/Personal Bonus, prices, availability, requested leaflets, lists, organic search/recommendations, Bonuskaart, receipts, cart/checkout, service and recall notices. No authentication, payment, integrity, permission, TLS, proxy, domain block or SDK deletion changes. Existing ten patches and generated metadata remain untouched.

## Test record

| Test | Status |
|---|---|
| Original XAPK and all split manifest identity | PASS (static) |
| Exact target method shapes and referenced operations | PASS (static) |
| Original empty result and caller inspection | PASS (static) |
| Morphe compilation / bundle build | NOT RUN locally; PR CI required |
| Generated catalogue includes two default-off patches | NOT RUN |
| Apply patches to original XAPK (individually and combined) | NOT RUN |
| Native banner and sponsored category screenshots before/after | NOT RUN |
| Homepage/search/recommendation/overlay/carousel/Flutter/WebView/video visual regression | NOT RUN |
| Ad-specific network requests and redacted before/after measurement | NOT RUN |
| Empty space, scrolling, placeholders, invisible click targets | NOT RUN |
| Crashes, startup, cache and background retry loops | NOT RUN |
| Normal product search/results, price and availability | NOT RUN |
| Bonus, Personal Bonus, leaflet, Bonuskaart, receipts, lists | NOT RUN |
| Cart and checkout, login, service/recall notices | NOT RUN |
| AMOLED and Agent 7 settings integration | NOT RUN |
| Existing privacy patches compatibility | NOT RUN |

No screenshots or network capture exist; no claim of complete advertisement removal. Do not enable by default or ship before successful compilation and original-versus-patched regression testing. Follow docs/runtime-validation.md and add a test account/profile, matched consent and navigation state, timestamps, redacted request counts per operation, and screenshots without account or purchase information. Record remaining ad mechanisms rather than hiding failures.
