# Portfolio API

포트폴리오의 프로젝트와 사용 기술을 조회하고, 문의를 접수해 Oracle에 저장하는 Kotlin·Spring Boot REST API입니다.
[youngwon.me](https://youngwon.me)의 공개 홈은 정적 콘텐츠로 구성되며, 프런트엔드 저장소에서 API를 호출하는 예제를 제공합니다.

[프런트엔드 앱](https://github.com/yw7148/youngwon-frontend/tree/main/apps/portfolio) · [프로젝트 조회 예제](https://github.com/yw7148/youngwon-frontend/tree/main/examples/portfolio-sdk) · [OpenAPI 명세](src/main/openapi/portfolio-api.yaml) · [로컬 실행](#로컬-실행)

```sh
curl -fsS https://portfolio-api.youngwon.me/api/v1/projects
```

프로젝트 목록을 JSON 배열로 반환합니다. 등록된 프로젝트가 없으면 `[]`를 반환합니다.

## API

- `GET /api/v1/projects` — 프로젝트 목록
- `GET /api/v1/projects/{projectId}/programs` — 해당 프로젝트에서 사용한 기술과 관련 링크
- `POST /api/v1/contacts` — `name`, `email`, `message`를 받아 문의를 저장하고 `201 Created`와 `{"success":true}` 반환
- `GET /admin-api/contacts` — 접수된 문의를 최신순으로 조회하며 `page`와 `size`로 페이지 지정

운영 환경에서는 Gateway가 관리자 API의 Bearer 토큰과 `ADMIN` 역할을 확인하며, Kubernetes NetworkPolicy가 백엔드 HTTP 접근을 Gateway 파드로 제한합니다. 백엔드에 직접 연결하면 관리자 API가 인증 헤더 없이 응답하므로 서버 포트를 외부에 직접 공개하지 마세요. [Gateway](https://github.com/yw7148/gateway-server) · [운영 설정](https://github.com/yw7148/server/tree/main/apps/portfolio)

<a name="local-oracle-db"></a>

## 로컬 실행

JDK 17과 Docker Compose가 필요합니다. 저장소 루트에서 Oracle이 준비될 때까지 기다린 뒤 서버를 시작합니다.

```sh
docker compose up -d --wait oracle
PROFILE=local SERVER_ADDRESS=127.0.0.1 ./gradlew bootRun
```

다른 터미널에서 `curl -fsS http://127.0.0.1:8080/api/v1/projects`로 확인합니다. Flyway가 스키마를 만들고, 새 DB의 프로젝트 목록은 비어 있습니다.

- 기본 DB 주소는 `jdbc:oracle:thin:@localhost:1521/FREEPDB1`이고, 로컬 사용자와 비밀번호는 모두 `portfolio`입니다. 앱에서 `LOCAL_DB_URL`, `LOCAL_DB_USER`, `LOCAL_DB_PW`로 바꿀 수 있습니다.
- 연결이 실패하면 `docker compose ps`에서 Oracle이 `healthy`인지 확인하고, 포트 `1521` 충돌 여부와 Compose·앱의 DB 설정을 확인하세요. DB를 중지하려면 `docker compose stop oracle`을 실행합니다.

## 빌드와 테스트

```sh
./gradlew clean test bootJar
```

빌드는 저장소에 포함된 명세의 SHA-256을 검증하고 Kotlin/Spring 인터페이스와 모델을 생성합니다. Gradle 의존성을 처음 받으려면 인터넷 연결이 필요하며, 일반 빌드에는 GitHub 인증이 필요 없습니다.

테스트는 단위·MVC·모듈 경계·Oracle 통합 테스트로 구성됩니다. Oracle 통합 테스트는 Testcontainers가 별도 DB를 시작하므로 Compose DB를 미리 띄울 필요가 없습니다. Docker를 사용할 수 없으면 Oracle 통합 테스트가 건너뛰어집니다. [CI 워크플로](.github/workflows/ci.yml)

## 코드 살펴보기

- [프로젝트 조회](src/main/kotlin/me/youngwon/portfolio/api/ProjectsApiController.kt)와 [문의 접수](src/main/kotlin/me/youngwon/portfolio/api/ContactsApiController.kt)에서 각 요청의 진입점을 볼 수 있습니다. 도메인 로직은 Spring Modulith의 [project](src/main/kotlin/me/youngwon/portfolio/project)와 [contact](src/main/kotlin/me/youngwon/portfolio/contact) 모듈에 있습니다.
- [Flyway 마이그레이션](src/main/resources/db/migration)에서 테이블과 인덱스 변경 이력을, [Kotlin 전환 기록](docs/refactoring-to-kotlin.md)에서 REST API 구조로 옮긴 배경을 볼 수 있습니다.

<details>
<summary>외부 API 계약 업데이트</summary>

빌드는 버전과 SHA-256을 기록한 [계약 고정 파일](gradle/portfolio-contract.properties)과 저장소의 [OpenAPI 사본](src/main/openapi/portfolio-api.yaml)을 사용합니다. 명세만 검증하려면 `./gradlew openApiValidate`를, 서버 코드를 생성하려면 `./gradlew openApiGenerate`를 실행합니다. 생성 경로는 `build/generated/openapi/src/main/kotlin`입니다.

계약은 비공개 `yw7148/youngwon-api-contracts` 저장소에서 수정하고 릴리스합니다. 읽기 권한이 있는 유지보수자는 아래의 `version`을 배포된 버전으로 바꿔 릴리스 자산을 검증한 뒤 사본과 고정 파일을 함께 갱신합니다.

```sh
version=0.1.0
assets=$(mktemp -d)
gh release download "portfolio/v$version" --repo yw7148/youngwon-api-contracts \
  --pattern portfolio-api.yaml --pattern '*.tgz' --pattern SHA256SUMS --dir "$assets"
(cd "$assets" && shasum -a 256 -c SHA256SUMS) && \
  ./gradlew updatePortfolioContract \
    -PportfolioContractVersion="$version" \
    -PportfolioContractFile="$assets/portfolio-api.yaml" \
    -PportfolioContractSha256="$(awk '$2 == "portfolio-api.yaml" { print $1 }' "$assets/SHA256SUMS")"
./gradlew clean test bootJar
```

</details>

<details>
<summary>릴리스와 운영 설정</summary>

[릴리스 워크플로](.github/workflows/release.yml)는 Git 태그를 푸시하면 테스트 후 GitHub Release를 만들고, `yw7148/portfolio` 이미지를 태그 버전과 `latest`로 Docker Hub에 게시합니다. 이미지 게시에는 `DOCKERHUB_USERNAME`과 `DOCKERHUB_TOKEN`이 필요합니다.

운영에서는 `PROFILE=prod`로 포트 `9001`을 사용하고, `DB_URL`, `DB_USER`, `DB_PW`를 런타임 환경 변수로 주입합니다. [프로필 설정](src/main/resources/application.yml) · [GitOps 배포 설정](https://github.com/yw7148/server/tree/main/apps/portfolio)

</details>

## 라이선스

[MIT](LICENSE)
