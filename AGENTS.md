# AGENTS.md — Shine Android Guidelines

Hướng dẫn ngắn gọn cho các rule **không** tự động kiểm tra được bằng lint/hook.
> **Automated checks:** Hook `.agents/hooks.json` (`Stop`) tự chạy `spotlessCheck`, `detekt` (gồm `compose-rules`, cấm `GlobalScope`, cấm hardcode `Dispatchers` trong `*ViewModel.kt`, cấm `collectAsState` ngoài widget) và `checkModuleGraph` khi chạm file build/dependency.

## 1. Tổng quan & Tech Stack
- **App:** `com.example.shine` (API: `https://employer-api.dev.hodfords.uk/`), minSdk `26`, compileSdk/targetSdk `37`, Java 17.
- **Stack:** Kotlin `2.4.20`, AGP `9.4.1`, KSP `2.3.12`, Jetpack Compose + Material 3, **Navigation 3** (`1.2.0`), Hilt, Retrofit 3 + OkHttp 5 + Kotlinx Serialization, Room `2.8.5`, DataStore `1.2.1`, Paging 3, Coil, Glance.
- **Multi-module (NiA):** `:core:*` (model, common, database, datastore, session, network, socket, data, domain, designsystem, navigation, testing, SDK wrappers), `:feature:<name>:{api,impl}`, `:app`.

## 2. Kiến trúc & Navigation 3
- **UDF / Data:** `:core:data` là single source of truth; UI chỉ quan sát `StateFlow<UiState>` và gửi action qua public method của ViewModel. Tách Stateless Screen và Stateful Route.
- **Navigation 3 (`:api`/`:impl`):** Không dùng `NavHostController` hay String route cũ.
  - `:feature:<name>:api`: khai báo `@Serializable` `NavKey` (`UnauthenticatedNavKey`, `SelectWorkspaceNavKey`, `AuthenticatedNavKey`) và deep link contract.
  - `:feature:<name>:impl`: dùng `<Feature>NavigationModule` (`@InstallIn(SingletonComponent::class)`) đóng góp `EntryProviderInstaller` (`@IntoSet`), `HomeTabContentProvider` (`@IntoMap @HomeTabKey(...)` nếu có tab Home), và `BackStackMatcher<*, NavKey>` (`@IntoSet`).
  - `:app` chỉ giữ thin composition root (`ShineApp`, `AppViewModel`, `DeepLinkConfig`).
- **Module boundaries:** Không phụ thuộc chéo `:feature:<other>:impl`; `:core:model` phải thuần JVM (chi tiết do `./gradlew checkModuleGraph` kiểm soát).

## 3. Quy ước Code (ngoài Detekt/Spotless)
- **Immutability:** `UiState` là `data class` với các `val`; cập nhật bằng `_uiState.update { it.copy(...) }`.
- **DI & Coroutines:** `@HiltViewModel` inject Repository qua interface; launch coroutine trong `viewModelScope`.
- **Error handling:** Lỗi mạng/HTTP map thành `AppException(error, serverMessage)`; hiển thị qua `UiText` hoặc `errorMessage` trong `UiState`.
- **Comments:** Giữ nguyên các comment giải thích nghiệp vụ hiện có.
- **Inspection:** Sau khi sửa file Kotlin/Java (kể cả `test`, `androidTest`, `testFixtures`, `:core:testing`), chạy `studio_analyze_file` và xử lý hết `ERROR`/`WARNING`.
- **Git & Spec/Plan:** Không tự động `git commit` khi user chưa yêu cầu. Các file spec/plan trong `docs/superpowers/` được gitignore và **không được chứa lệnh git** (`git add`, `git commit`, ...).

## 4. Testing Standards
- **Fake-first:** Ưu tiên Fake từ `:core:testing` hoặc `testFixtures`; chỉ dùng Mockito cho Android/SDK boundary không thể fake gọn. Tránh `mockStatic` và reflection.
- **Naming:** `given_when_then` (ví dụ `stateIsInitialLoading_whenInitialized`).
- **ViewModel tests:** Dùng `MainDispatcherRule`. Mặc định theo kiểu NiA cho `StateFlow`:
  ```kotlin
  backgroundScope.launch(UnconfinedTestDispatcher()) { viewModel.uiState.collect() }
  assertEquals(expected, viewModel.uiState.value)
  ```
  Chỉ dùng Turbine (`app.cash.turbine.test`) cho chuỗi nhiều emission liên tiếp, cold `Flow`, `SharedFlow`/`Channel` event, hoặc timeout `WhileSubscribed`.
- **Data / DB tests:** `:core:network` dùng `MockWebServer`; `:core:data` dùng Fake DAOs/APIs; `:core:database` (`src/androidTest`) kế thừa `DatabaseTest` với `Room.inMemoryDatabaseBuilder`.

## 5. Lệnh thường dùng
```bash
./gradlew checkModuleGraph                      # Kiểm tra dependency giữa các module
./gradlew spotlessApply                         # Tự động format code (ktlint)
./gradlew detekt                                # Kotlin & Compose static analysis
./gradlew testDebugUnitTest :app:testDevDebugUnitTest
./gradlew :app:assembleDevDebug
./gradlew lintDebug :app:lintDevDebug
```
