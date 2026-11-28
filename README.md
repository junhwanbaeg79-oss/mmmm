# Telekinesis (Fabric 1.20.1 통합 빌드 패키지)

## .jar 빌드 방법
1. 이 압축 파일을 폴더에 풉니다.
2. 공식 Fabric Example Mod(1.20.1)의 `gradle/` 폴더, `gradlew`, `gradlew.bat` 파일을 이 폴더에 복사합니다. (또는 IntelliJ IDEA에서 `build.gradle`을 프로젝트로 엽니다.)
3. 터미널에서 `./gradlew build` (Windows는 `gradlew.bat build`)를 실행합니다.
4. `build/libs/telekinesis-1.0.0.jar` 파일을 `.minecraft/mods` 폴더에 넣습니다.

## 인게임 사용법
- `Q`: 아이템 떨구기
- `R`: 주변 드롭 아이템을 등 옆 공중으로 끌어오기 / 다시 누르면 해제
- `우클릭`: 바라보는 방향으로 아이템 던지기
