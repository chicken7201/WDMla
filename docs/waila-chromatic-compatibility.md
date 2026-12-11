# Waila / ChromaticTooltips 호환성

## 조사 범위와 선택

Waila [1.9.5 → 1.20.2 변경 내역](https://github.com/GTNewHorizons/waila/compare/1.9.5...1.20.2),
[1.20.2 소스](https://github.com/GTNewHorizons/waila/tree/1.20.2/src/main/java/mcp/mobius/waila),
ChromaticTooltipsCompat [1.0.40-GTNH](https://github.com/GTNewHorizons/ChromaticTooltipsCompat/tree/1.0.40-GTNH)
및 [1.1.10-GTNH](https://github.com/GTNewHorizons/ChromaticTooltipsCompat/tree/1.1.10-GTNH)를 비교했다.
후자는 `after:Waila@[1.20.2,)`를 선언한다. 선택적 순서 의존성이어도 Waila가 설치되어 있으면 버전 범위를 만족해야 한다.

WDMla는 Waila의 문자열 기반 HUD를 네이티브 컴포넌트 트리로 교체했다. 따라서 공개 provider 인터페이스만 맞춰서는
Compat가 요구하는 내부 렌더링 ABI를 충족하지 못한다. 네이티브 HUD를 ChromaticTooltips 컴포넌트로 직접 감싸고,
레거시 클래스를 실제 구현과 함께 복원하는 방식을 선택했다. 외부 모드의 JAR, 의존성 선언, Mixin 설정은 수정하지 않는다.

## Waila 변경점 및 WDMla 상태

| 영역 | 1.9.5 이후 변경 | 대응 |
| --- | --- | --- |
| Provider API | `hasAdvancedBody` → `hasWailaAdvancedBody`; 고급 본문 callback | 현대 이름은 기존 구현에 존재. 이전 이름도 default callback으로 연결해 구 provider를 유지 |
| 렌더 토큰 | 일반 쉼표에서 U+0082 구분자로 전환 | 기존 WDMla parser가 양쪽 지원. 복원한 `Tooltip`도 양쪽 지원 |
| 가변 너비 | `IWailaVariableWidthTooltipRenderer`, bar 길이/overflow 개선 | 기존 네이티브 처리 유지, 레거시 renderer 클래스와 폭 API 복원 |
| 아이템 | 작은 stack 아이콘, `create` overload | 기존 작은 아이콘 지원 유지, 누락된 단일 인자 및 수량 overload 복원 |
| 게이지 | RF/범용 bar, 빈 탱크, fluid tint/gradient, GTNHLib 숫자 포맷 | 기존 네이티브 parser 유지. 기본 renderer 클래스와 원본 gradient/RF 텍스처도 제공 |
| 엔티티 | 3D 엔티티 아이콘 | 네이티브 아이콘 유지, 레거시 `EntityIconRenderer` 복원 |
| HUD 편집 | `DashboardHud`, `beginBox`/`endBox` overload, `isOverlayVisible` | 선택적 Dashboard API로 복원하고 양쪽 HUD 경로에서 사용 |
| 네트워크 | 1.19.29부터 압축 NBT 길이를 short → int로 확장 | 32비트 송신, 현대/구 short 응답 수신, 잘못된 길이 사전 거부 |
| 수명 관리 | GUI가 열렸을 때 갱신 중지, FMP accessor 참조 해제 | 기존 GUI 표시 정책 유지, FMP reset 및 타깃/Chromatic 캐시 해제 추가 |
| 기타 | GUI factory, mod 판별, ColorUtils | 기존 GUI factory 유지, 누락된 공개 헬퍼와 API 구현 진입점 복원 |

복원한 레거시 소스는 Waila 1.20.2를 바탕으로 한다. Fluid 색상은 Forge fluid registry에서 조회하여 GT++ 하드 의존성을
추가하지 않는다. 레거시 TrueTyper renderer는 Minecraft의 활성 폰트로 측정·출력한다. provider 등록과 IMC 수신,
`Waila` Mod ID, 네트워크 채널 이름은 유지한다. `mcmod.info`의 Waila 버전과 `@Mod` 버전을 **1.20.2**로 일치시킨다.

## ChromaticTooltipsCompat 연동과 충돌 처리

외부 Compat는 `IWailaDataProvider`로 HUD를 확장하지 않는다. 다음 내부 클래스에 Mixin을 적용한다.

| Mixin | 의존하는 내용 |
| --- | --- |
| `OverlayRendererMixin` | `doRenderOverlay(Tooltip)` overwrite, `renderOverlay` HEAD inject. 1.1.10은 Dashboard box hook도 호출 |
| `TooltipMixin` | 위치/크기 계산 overwrite, `pos`, `hasIcon`, `w/h/x/y/ty`, `offsetX`, `maxStringW`, 높이 계산 메서드 shadow |
| `TooltipInvoker` | 위 필드, `stack` accessor 및 `draw`/`draw2nd` invoker |
| `TooltipHandlerWailaMixin` | NEI item-tooltip의 Waila mod-name footer 제거. `wailaEnabled`와 무관하게 선택됨 |

외부 `WAILAComponent`는 이 accessor/invoker로 레거시 tooltip을 ChromaticTooltips body 안에서 다시 그린다.
WDMla는 위 대상들을 그대로 제공하므로 외부 Mixin의 대상을 없애거나 강제로 비활성화하지 않는다.
다만 일반 HUD 이벤트에서는 레거시 `OverlayRenderer.renderOverlay`를 호출하지 않는다.

실제 경로는 `RootComponent.renderHUD` → `ChromaticTooltipsBridge` → `NativeChromaticTooltip`이다.
`TooltipRequest("waila", TooltipTarget.EMPTY, ...)`의 body에 네이티브 트리를 넣어 기존 Waila 테마/리소스팩을 사용한다.
네이티브 트리는 foreground만 그리고 배경은 ChromaticTooltips가 담당한다. 3D 아이콘, 게이지, 진행 애니메이션과
파괴 진행률은 WDMla 구현을 유지한다. 외부 Mixin은 복원된 레거시 클래스에만 적용되므로 이 경로를 덮어쓰지 않는다.
추가 HUD 이벤트 핸들러나 WailaTickHandler를 등록하지 않아 이중 HUD를 만들지 않는다.
ChromaticTooltips가 설치되면 기존 inventory mod-name footer도 생략하여 중복을 피한다.

## 선택적 설치와 설정

- ChromaticTooltips와 Dashboard는 `compileOnly`, Compat는 검증용 JAR로만 사용한다. 최종 JAR에 외부 모드를 포함하지 않는다.
- 관련 모드가 없으면 기존 WDMla 테마로 표시한다. 선택적 클래스는 로드 여부를 확인한 뒤 접근한다.
- `WDMla/general.cfg`의 `chromaticTooltips`를 끄면 기본 네이티브 테마를 사용한다.
- 외부 Compat의 `wailaEnabled=false`도 존중한다. Compat 자체의 NEI 등 다른 연동은 그대로 둔다.
- 외부 Compat 없이 ChromaticTooltips만 설치해도 네이티브 연동이 작동한다. Waila 전용 테마가 없으면 ChromaticTooltips의 기본 renderer를 사용한다.
- 리소스팩 재적용, GUI 전환, 타깃 소실, 월드 종료 시 themed layout을 해제한다.
- 지원하지 않는 Chromatic API가 감지되면 오류를 한 번 기록하고 기본 WDMla 테마로 돌아간다.

## 자동 검증

`gradlew test`는 다음 배포 JAR을 별도 configuration으로 받아 바이트코드만 검사한다. 검증용 JAR은 테스트 runtime에도 넣지 않는다.

- Waila **1.20.2**: `api` 전체의 공개 멤버, 기본 tooltip renderer 전체, 렌더링/색상/config 헬퍼의 JVM descriptor와 static/public 접근성 비교.
- Compat **1.0.40-GTNH**, **1.1.10-GTNH**: 각 버전의 Waila Mixin 4개 모두에 대해 shadow/accessor/invoker/overwrite/injection 대상 확인.
- ChromaticTooltips **1.0.17-GTNH**, **1.1.1-GTNH**: 네이티브 bridge의 모든 Chromatic 메서드/필드 참조가 양쪽 API에 존재하는지 비교.
- ChromaticTooltips/Dashboard가 없는 runtime에서 bridge, HUD root, 레거시 renderer 진입 클래스의 로딩과 메서드 연결 확인.
- 압축 후 64 KiB가 넘는 NBT 왕복, 구 short 응답, null sentinel, 잘못된 길이 확인 및 기존 회귀 테스트.
- 연속 NBT 레코드를 읽을 때 뒤따르는 레코드/데이터를 보존하는지 확인.

2026-12-12 최종 실행 결과: `gradlew build --offline --console=plain` **성공**, 테스트 **30개 통과 / 실패 0개**.
`checkstyleMain`, `checkstyleTest`, Javadoc, API/source/dev/배포 JAR 생성까지 완료했다.
완성된 배포 JAR의 Waila metadata는 1.20.2이며, 필요한 호환 클래스와 텍스처가 포함되어 있다.
`com/slprime/**`, `com/gtnewhorizons/dashboard/**` 외부 클래스가 번들에 없는 것도 확인했다.
Javadoc은 API JAR에 동봉된 구현 소스를 잘못 읽지 않도록 프로젝트 sourcepath를 명시한다.

이 검증은 Mixin 엔진을 실행한 실제 게임 기동이나 OpenGL 출력 비교를 대신하지 않는다.
전체 GTNH 2.9.0 / Daily 2026-12-11+885 클라이언트의 기동·화면 검증은 별도로 필요하다.
구 short 프로토콜은 **수신** 호환이다. WDMla 서버의 송신은 현재 GTNH와 같은 int 형식이므로
1.19.29 이전 Waila 클라이언트를 해당 서버에 접속시키는 조합은 지원 범위에 포함하지 않는다.

## 게임 내 확인 항목

1. GTNH 2.9.0과 Daily에서 기존 Waila JAR을 제거하고 WDMla JAR 하나로 교체한다.
2. 관련 모드 없음 / ChromaticTooltips만 / ChromaticTooltips+Compat 설치 조합에서 기동한다.
3. 블록, 탱크, GT 기계, 생물/비생물 엔티티의 아이콘·텍스트·게이지가 한 번씩 표시되는지 확인한다.
4. `wailaEnabled` 및 네이티브 연동 설정의 활성/비활성, 위치/배율, F3+T, 타깃 전환, 재접속을 확인한다.
5. Dashboard가 있으면 HUD 숨김·이동·배율과 preview를 확인한다.
6. 서버 접속 시 큰 NBT가 있는 엔티티/기계와 기존 Waila addon의 IMC/provider 등록을 확인한다.

로컬 release workflow, 외부 모드, `.venv`는 변경하지 않는다. 커밋 및 push는 수행하지 않는다.
