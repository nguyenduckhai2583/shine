# AGENTS.md — Shine Android Project Guidelines

Tài liệu này cung cấp toàn bộ hướng dẫn, quy chuẩn kiến trúc, công nghệ và các quy tắc phát triển dành cho các AI Agent và Developer khi làm việc trên dự án **Shine**.

---

## 1. Tổng quan Dự án (Project Overview)

- **Tên dự án:** Shine
- **Nền tảng:** Android (Native)
- **Package name:** `com.example.shine`
- **Mục tiêu:** Ứng dụng điều phối công việc, giao tiếp doanh nghiệp (Workspace, Channels, Direct Messages, Project/Planix Management, Profile).
- **API Server:** `https://employer-api.dev.hodfords.uk/`

---

## 2. Công nghệ & Thư viện Chính (Tech Stack)

| Thành phần | Công nghệ / Thư viện | Phiên bản / Ghi chú |
| :--- | :--- | :--- |
| **Language & SDK** | Kotlin, Java 17 | Kotlin `2.4.20`, compileSdk/targetSdk `37`, minSdk `26` |
| **Build System** | Gradle Version Catalogs (`libs.versions.toml`), AGP | AGP `9.4.1`, KSP `2.3.12` |
| **UI Framework** | Jetpack Compose + Material 3 | Compose BOM `2026.09.00` |
| **Navigation** | **AndroidX Navigation 3** (mới nhất) | `androidx.navigation3:navigation3-runtime:1.2.0`, `navigation3-ui` |
| **Dependency Injection** | Dagger Hilt | `hilt-android:2.60.1`, Hilt Navigation Compose |
| **Networking** | Retrofit 3 + OkHttp 5 | `retrofit:3.0.0`, `okhttp:5.5.0`, Kotlinx Serialization Json |
| **Local Storage** | Room Database + DataStore Preferences | Room `2.8.5`, DataStore `1.2.1` |
| **Paging** | AndroidX Paging 3 | Paging Compose `3.3.6`, `RemoteMediator`, `PagingSource` |
| **Image Loading** | Coil Compose | `io.coil-kt:coil-compose:2.7.0` |
| **Testing** | JUnit 4, Kotlinx Coroutines Test, Turbine, Robolectric, MockWebServer, Paging Testing, Room Testing | Ưu tiên Fake (`:core:testing`, `testFixtures`); dùng Robolectric cho Android APIs (`Uri`, `Intent`, `Bundle`); hỗ trợ DAO `androidTest` |

---

## 3. Cấu trúc Thư mục (Project Structure)

Dự án đang áp dụng **Multi-module Architecture (theo chuẩn Google Now in Android)** kết hợp **Clean Architecture** & UDF:

```
Shine/
├── core/
│   ├── model/                     # Pure data models (Channel, DirectMessage, User, Workspace, Project, LocationData, Session, SyncStatus, SignInStatus)
│   ├── common/                    # Core utilities, Dispatchers, NetworkMonitor, AppLifecycleMonitor, AppException, UiText
│   ├── crashlytics/               # Pure SDK wrapper for Firebase Crashlytics (CrashReporter)
│   ├── database/                  # Room Database (ShineDatabase), Entities, DAOs, DatabaseModule
│   ├── datastore/                 # DataStore Preferences (Session, Tokens, Workspace), DataStoreModule
│   ├── session/                   # SessionManager, SessionCleaner, SessionPreloader
│   ├── network/                   # Retrofit APIs, DTOs & Mappers, OkHttp Interceptors, NetworkModule
│   ├── socket/                    # Socket.IO engine, SocketService, SocketLifecycleManager, SocketMediator, SocketModule
│   ├── data/                      # Repository (interfaces & impls), Paging (PlanixRemoteMediator), Sync (Worker & Scheduler), DataModule
│   ├── domain/                    # Use Cases (SignOutUseCase), Domain Interactors & Coordinators, DomainModule
│   ├── designsystem/              # Design system, Theme, Components, Icons
│   ├── navigation/                # Navigation 3 core (NavKeyMarkers, AppNavigator, EntryProviderInstaller, DeepLinkConfig, AppDeepLinkMatcher, AppDeepLinkHandler)
│   ├── alarm/                     # Pure SDK wrapper for AlarmManager, audio & vibrator (AlarmScheduler, AlarmSchedule)
│   ├── fcm/                       # Pure SDK wrapper for Firebase Messaging token (FcmClient)
│   ├── location/                  # Pure SDK wrapper for FusedLocationProviderClient (LocationClient)
│   ├── payment/                   # Pure SDK wrapper for Google Play Billing (PaymentEngine)
│   └── testing/                   # Shared test fakes, rules (MainDispatcherRule) & fixtures
├── feature/                       # Mỗi feature tách thành :api (NavKeys, DeepLink contracts) & :impl (UI, ViewModel, Service/Receiver, NavigationModule)
│   ├── alarm/{api,impl}           # Alarm list, configuration, AlarmReceiver, BootAlarmReceiver, AlarmRingingService
│   ├── auth/{api,impl}            # Authentication (SignIn)
│   ├── camera/{api,impl}          # Camera capture & Media preview
│   ├── channel/{api,impl}         # Channels list, creation & details
│   ├── conversation-settings/{api,impl} # Channel & DM settings
│   ├── dm/{api,impl}              # Direct messages list & details
│   ├── home/{api,impl}            # Dashboard container, drawer, settings & HomeTabContentProvider map
│   ├── map/{api,impl}             # Map, location view, LocationService & LocationServiceController
│   ├── notification/impl          # Push notifications (AppFirebaseMessagingService, NotificationHelper, NotificationChannelManager)
│   ├── payment/{api,impl}         # Subscription / payment flow
│   ├── planix/{api,impl}          # Planix / Project management
│   ├── profile/{api,impl}         # User profile & avatar update
│   ├── share/{api,impl}           # Direct share flow
│   ├── shortcut/{api,impl}        # Dynamic App Shortcuts (AppShortcutManager, ShortcutTrampolineActivity)
│   ├── widget/impl                # Glance AppWidget (ChannelsGlanceWidget, ChannelsWidgetSyncManager, ChannelsWidgetRefreshWorker)
│   └── workspace/{api,impl}       # Workspace selection & management
└── app/
    ├── src/main/java/com/example/shine/
    │   ├── ShineApplication.kt    # Application class, @HiltAndroidApp
    │   ├── MainActivity.kt        # Single Activity, Compose & Deep Links
    │   ├── core/di/               # AppConfigModule (DeepLinkConfig, NetworkConfig, SocketConfig), AppCrashlyticsModule
    │   └── ui/navigation/         # Thin composition root (ShineApp, AppViewModel)
    ├── src/dev/res/xml/           # Flavor-specific shortcuts.xml (com.example.shine.dev)
    └── src/prod/res/xml/          # Flavor-specific shortcuts.xml (com.example.shine)
```

---

## 4. Quy tắc Thiết kế & Kiến trúc (Architectural Guidelines)

### 4.1. Modern Android Architecture & Unidirectional Data Flow (UDF)
- **Tầng Data (:core:data):** Đóng vai trò là *Single Source of Truth* cho toàn bộ ứng dụng. Cung cấp các Repository interfaces (Public API) cho các tầng UI/Feature tiêu thụ, và đóng gói chi tiết triển khai (Room, Network, DataStore, Paging 3, Sync Worker).
- **Tầng UI:** 
  - Chỉ quan sát trạng thái qua `StateFlow<UiState>` từ `ViewModel`.
  - Mọi sự kiện từ người dùng (User Actions) gửi tới ViewModel thông qua các public method.
  - Sử dụng Stateless Composable cho UI rendering và Stateful Composable (Route) để liên kết ViewModel.

### 4.2. Quản lý Điều hướng (Jetpack Navigation 3 — Now in Android `:api`/`:impl` Pattern)
> [!IMPORTANT]
> Dự án sử dụng **Jetpack Navigation 3** (không dùng NavHostController / Navigation 2 XML / chuỗi String route cũ), tách mỗi feature thành `:feature:<name>:api` (`shine.android.feature.api`) và `:feature:<name>:impl` (`shine.android.feature.impl`).

- **Khai báo NavKey & Contracts (`:feature:<name>:api`):** Mỗi feature khai báo `NavKey` kế thừa marker interface từ `:core:navigation` (`UnauthenticatedNavKey`, `SelectWorkspaceNavKey`, `AuthenticatedNavKey`) cùng annotation `@Serializable`, và các deep link URI builder/pattern (ví dụ `ChannelDeepLinks`, `DmDeepLinks`).
  ```kotlin
  @Serializable
  data object HomeNavKey : AuthenticatedNavKey

  @Serializable
  data class ChannelDetailNavKey(val channelId: String) : AuthenticatedNavKey
  ```
- **Quản lý BackStack & Composition Root (`:app`):**
  - `ShineApp.kt` sử dụng một `NavDisplay` duy nhất với `rememberNavBackStack(...)`, `rememberAppNavigator(...)`, và decorators:
    - `rememberSaveableStateHolderNavEntryDecorator()`
    - `rememberViewModelStoreNavEntryDecorator()`
    - `rememberResultEventBusNavEntryDecorator()`
  - `AppViewModel` inject `Set<@JvmSuppressWildcards EntryProviderInstaller>` do các module `:feature:*:impl` đóng góp qua Hilt `@IntoSet`; `ShineApp` chỉ cần gọi `entryProviderInstallers.forEach { it.install(this, navigator) }` và điều phối Auth Guard bằng `LaunchedEffect(authState)`.
- **Đóng gói điều hướng trong từng Feature (`:feature:<name>:impl`):**
  - Mỗi feature `:impl` cung cấp `<Feature>NavigationModule` (`@Module @InstallIn(SingletonComponent::class)`) đóng góp:
    - `@Provides @IntoSet fun provide*Entry(): EntryProviderInstaller` — tự đăng ký `entry<*NavKey>` và khởi tạo `hiltViewModel()` gắn đúng vòng đời `NavEntry`.
    - (Nếu có tab trong Home) `@Provides @IntoMap @HomeTabKey(HomeTab.*) fun provide*TabContent(): HomeTabContentProvider` để `:feature:home:impl` render tab mà không phụ thuộc trực tiếp vào feature khác.
  - Các feature chỉ được phụ thuộc vào `:feature:<other>:api` của nhau, **tuyệt đối không** phụ thuộc chéo vào `:feature:<other>:impl`.
- **Kiến trúc DeepLink (Phi tập trung theo từng Feature):**
  - `:app` chỉ cung cấp `DeepLinkConfig(BuildConfig.DEEP_LINK_HOST)` trong `AppConfigModule` và khai báo `<intent-filter>` trong `AndroidManifest.xml`.
  - Mỗi feature `:impl` tự đăng ký `BackStackMatcher<*, NavKey>` của mình qua Hilt `@IntoSet` (dùng `AppDeepLinkMatcher` / `UriDeepLinkMatcher` / custom `DeepLinkMatcher` với `.withBackStack { listOf<NavKey>(HomeNavKey, it.key) }`).
  - `AppDeepLinkHandler` trong `:core:navigation` nhận `Set<@JvmSuppressWildcards BackStackMatcher<*, NavKey>>` qua Hilt và khớp cả Web URL, internal URI (`shine://alarms`, `shine://home`), lẫn App Shortcuts via Intent Extras.
  - `AppNavigator.setBackStack(...)` phối hợp với `AuthState.Authenticated` để đảm bảo Auth Guard trước khi hiển thị màn hình đích.

### 4.3. Quản lý Phiên (Session) & Xác thực
- **SessionLocalDataSource:** Quản lý `Session` (Token, RefreshToken, User, WorkspaceId) lưu trữ bảo mật trong DataStore.
- **SessionProvider (:core:datastore):** In-memory cache (`StateFlow<Session?>`) cung cấp token và workspaceId đồng bộ tức thì cho `AuthInterceptor` mà không block disk I/O.
- **SessionManager (:core:data):** Quản lý vòng đời phiên toàn ứng dụng trên `ApplicationScope`. Lắng nghe sự thay đổi của session, tự động dọn dẹp tập trung toàn bộ Room Database (`ShineDatabase.clearAll()`), in-memory database, cache DMs và WorkManager sync tasks khi phiên bị hủy (Sign out hoặc 401 token refresh fail).
- **Tự động làm mới Token:** 
  - `AuthInterceptor` thêm header `Authorization: Bearer <token>` vào request.
  - `TokenRefreshScheduler` / `TokenRefresher` quản lý chu kỳ làm mới token trước khi hết hạn. Khi refresh thất bại, `TokenRefresher` chỉ cần xóa session và để `SessionManager` tự động kích hoạt dọn dẹp.

### 4.4. Xử lý Lỗi (Error Handling)
- **Tập trung hóa AppException:** Tất cả lỗi mạng, máy chủ và không có Internet đều được chuyển đổi thành `AppException(val error: AppError, val serverMessage: String? = null)`.
- **ErrorMappingCallAdapterFactory:** Retrofit CallAdapter tự động bọc response lỗi HTTP và IO thành `AppException`.
- **Hiển thị thông báo trên UI:** Sử dụng `UiText` (hỗ trợ cả String tĩnh lẫn String Resource ID) hoặc gán thông điệp lỗi vào `errorMessage` của `UiState`.

### 4.5. Paging 3 & Caching
- Danh sách lớn (ví dụ: Planix list) sử dụng Room kết hợp **Paging 3** (`RemoteMediator` hoặc `PagingSource`) để hỗ trợ load phân trang vô tận và cache offline.

---

## 5. Quy chuẩn Viết Code & Phong cách (Coding Conventions)

1. **Immutability:**
   - UI State phải luôn là `data class` với các thuộc tính `val`.
   - Cập nhật state bằng `_uiState.update { current -> current.copy(...) }`.
2. **Dependency Injection:**
   - Sử dụng Hilt: Thêm `@HiltViewModel` cho tất cả ViewModels, inject repository thông qua interface thay vì class implementation cụ thể.
   - Dispatchers cho Coroutines cần được inject thông qua `@IoDispatcher`, `@DefaultDispatcher` từ `CoroutinesModule` để thuận tiện viết Unit Test.
3. **Coroutines & Scopes:**
   - Trong ViewModel, chỉ launch coroutines trong `viewModelScope`.
   - Thu thập Flow trên UI Compose bằng `collectAsStateWithLifecycle()`.
4. **Bảo tồn Comment & Tài liệu:** Giữ nguyên các comment giải thích nghiệp vụ quan trọng trong code hiện có.
5. **Kiểm tra Inspection & Module Graph sau khi chỉnh sửa (Post-Edit Verification):**
   - Sau khi tạo hoặc sửa bất kỳ file Kotlin/Java nào (bao gồm cả file `test`, `androidTest`, `testFixtures` và `:core:testing`), agent **bắt buộc** chạy `studio_analyze_file` trên **tất cả** các file vừa chạm vào.
   - Xử lý triệt để mọi `ERROR` và `WARNING` (unused imports/properties/parameters, redundant annotations, Kotlin inspection warnings) trước khi chạy test/build cuối cùng và bàn giao kết quả.
   - **Architecture Guardrail (`checkModuleGraph`):** Bất cứ khi nào tạo module mới hoặc sửa dependency trong `build.gradle.kts` / `settings.gradle.kts` / `libs.versions.toml`, agent **bắt buộc** chạy `./gradlew checkModuleGraph` trước khi bàn giao. Guardrail (`build-logic` plugin `shine.module.graph`, chạy đầu tiên trên CI `analysis.yml`) tự động chặn:
     1. `:feature:*:impl` phụ thuộc chéo `:feature:<other>:impl` hoặc `:app`.
     2. `:feature:*:api` phụ thuộc `:app`, `:feature:*:impl`, hoặc `:core:*` ngoài `{:core:model, :core:navigation, :core:common}` (trừ unit test).
     3. Mọi `:core:*` (kể cả `:core:testing`) phụ thuộc ngược lên `:feature:*` hoặc `:app`.
     4. `:core:model` mất tính pure JVM (apply Android plugin, kéo project khác hoặc thư viện `androidx.*`/`com.android.*`/`android.*` ngoài unit test).

---

## 6. Quy tắc Kiểm thử (Testing Standards)

> [!IMPORTANT]
> Dự án áp dụng **Now in Android (NiA) Testing Architecture** theo cấu trúc multi-module: Unit Tests nằm ngay tại module chứa mã nguồn (`:core/*/src/test`, `:feature/*/impl/src/test`, `:app/src/test`), `testFixtures` dùng cho shared local helpers/fakes (`:core:datastore`, `:core:session`, `:feature:shortcut:api`), `:core:testing` cung cấp Fakes/Rules dùng chung tầng core, và `:core:database/src/androidTest` chạy Instrumented SQLite tests cho Room DAOs.

- **Ưu tiên Fake thay cho Mockito (Fake-first):** Luôn sử dụng Fakes từ `:core:testing` (`Fake*Repository`, `Fake*Dao`, `Fake*UseCase`) hoặc `testFixtures` (`testSessionLocalDataSource()`). Chỉ dùng Mockito ở các boundary bên ngoài mà Android/SDK không thể fake gọn (ví dụ: Android framework, `WorkManager` nội bộ, hoặc Billing wrapper cấp thấp); **tránh** `mockStatic` không cần thiết, reflection, hoặc kéo cả feature graph vào test của `:app`.
- **Quy ước đặt tên (`given_when_then`):** Đặt tên test rõ trạng thái/ngữ cảnh và kỳ vọng, ví dụ `stateIsInitialLoading_whenInitialized`, `createChannel_updatesStateAndClosesDialog_whenSuccessful`.

### 6.1. Quy chuẩn Unit Test cho ViewModel
- Tự động quản lý `Dispatchers.Main` bằng `MainDispatcherRule` (`com.example.shine.core.testing.rules.MainDispatcherRule`):
  ```kotlin
  @get:Rule
  val mainDispatcherRule = MainDispatcherRule()
  ```
- **Kiểu NiA cho `StateFlow` (mặc định):** Khi kiểm tra trạng thái ổn định của `viewModel.uiState` (đặc biệt với `SharingStarted.WhileSubscribed(...)`), kích hoạt upstream bằng `backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }` rồi assert trực tiếp `viewModel.uiState.value`:
  ```kotlin
  @Test
  fun stateIsLoaded_whenDataEmitted() = runTest {
      backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }

      repository.sendAlarms(testAlarms)
      assertEquals(expected, viewModel.uiState.value)
  }
  ```
- **Khi nào dùng Turbine (`app.cash.turbine.test`):** Chỉ dùng Turbine khi cần kiểm tra **chuỗi nhiều emission liên tiếp** (ví dụ `Loading` -> `Success` / `Error`), cold `Flow`, `SharedFlow` / `Channel` one-off events, hoặc kiểm chứng hành vi hủy `WhileSubscribed` sau timeout.

### 6.2. Kiểm thử Tầng Dữ liệu & Database (Data & Database Testing)
- **`:core:network`:** Dùng `MockWebServer` cho Retrofit APIs, Interceptors, và CallAdapters; dùng Fake cho `SocketMediator` và `SessionLocalDataSource`.
- **`:core:data`:** Dùng Fake DAOs (`Fake*Dao`) & Fake APIs trong Unit Tests; kiểm thử `PagingSource` và `RemoteMediator` tách biệt.
- **`:core:database` (`src/androidTest`):** Kế thừa `DatabaseTest` dùng `Room.inMemoryDatabaseBuilder` để kiểm chứng query SQL thực tế (sort order, `OnConflictStrategy`, foreign keys, `PagingSource.LoadParams.Refresh`) trên SQLite thật.

---

## 7. Các Lệnh Thường dùng (Common Commands)

```bash
# Kiểm tra quy tắc kiến trúc multi-module (bắt buộc khi thêm module hoặc sửa dependency)
./gradlew checkModuleGraph

# Xuất đồ thị phụ thuộc giữa các module ra file Markdown Mermaid (mặc định: build/reports/module-graph/module-graph.md)
./gradlew printModuleGraph
./gradlew printModuleGraph -Pmodule=:feature:home:impl -Poutput=build/home-graph.md
./gradlew printModuleGraph -PincludeApp=true -PincludeTests=true

# Chạy unit test cho build-logic convention plugins
./gradlew :build-logic:convention:test

# Kiểm tra build dự án (app dùng flavor dev/prod)
./gradlew :app:assembleDevDebug

# Chạy toàn bộ Unit Tests trên toàn project
./gradlew testDebugUnitTest :app:testDevDebugUnitTest

# Chạy một lớp test cụ thể
./gradlew :feature:profile:impl:testDebugUnitTest --tests "com.example.shine.feature.profile.ProfileViewModelTest"

# Compile & chạy Room DAO Instrumented Tests (cần device/emulator)
./gradlew :core:database:assembleDebugAndroidTest
./gradlew :core:database:connectedDebugAndroidTest

# Kiểm tra lint
./gradlew lintDebug :app:lintDevDebug

# Kiểm tra code smells Kotlin & Compose (Detekt + compose-rules, dùng config/detekt/baseline.xml)
./gradlew detekt
./gradlew detektBaseline

# Kiểm tra & tự động format code (Spotless + ktlint)
./gradlew spotlessCheck
./gradlew spotlessApply
```

---

## 8. Quy trình Phát triển Đa Tác nhân (The 4-Agent Pipeline: SDD + TDD)

Dự án Shine hỗ trợ quy trình phát triển tính năng theo chu trình 4 Agent chuyên biệt (Skill-based):

```mermaid
flowchart LR
    PO[1. Yêu cầu tính năng] --> A1[spec-architect<br/>Lên Spec & Contract]
    A1 -->|Duyệt Spec| A2[tdd-developer<br/>Red-Green Unit Tests]
    A2 -->|Logic Pass 100%| A3[compose-implementer<br/>Vẽ UI Screen & Nav 3]
    A3 -->|Hoàn thành code| A4[jetpack-code-reviewer<br/>Soi lỗi & Blocker]
    A4 -->|Pass Review| Done[Merge Code Hoàn Hảo]
```

1. **[`spec-architect`](file:///Users/sunshine/.android-studio/skills/spec-architect/SKILL.md) (SDD):** Thiết kế DTO, Room Entity, MVI `UiState`/`UiAction`, `NavKey`, Test Matrix. *Tuyệt đối không viết code logic.*
2. **[`tdd-developer`](file:///Users/sunshine/.android-studio/skills/tdd-developer/SKILL.md) (TDD):** Viết Unit Test trước (Red) với Turbine & Fake Repository ➔ Triển khai logic ViewModel/Repository (Green) ➔ Chạy `./gradlew test...` đảm bảo pass 100%.
3. **[`compose-implementer`](file:///Users/sunshine/.android-studio/skills/compose-implementer/SKILL.md) (UI):** Dựng Stateless Screen, Stateful Route, Material 3, animations, phase deferral, kết nối Navigation 3 vào `ShineApp.kt`. *Không tự ý sửa business logic.*
4. **[`jetpack-code-reviewer`](file:///Users/sunshine/.android-studio/skills/jetpack-code-reviewer/SKILL.md) (Audit):** Quét Git Diff, phát hiện vi phạm UDF, recomposition thừa, rò rỉ bộ nhớ, hoặc thiếu test trước khi commit/merge.
5. **[`ecc`](file:///Users/sunshine/.android-studio/skills/ecc/SKILL.md) (Master Protocol):** Chu trình kỹ thuật 7 bước (`plan -> test -> implement -> review -> verify -> remember -> improve`), quy tắc chia nhỏ task 15 phút, và kiểm định chất lượng 6 bước tự động.
