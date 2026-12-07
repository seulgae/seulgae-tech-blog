# 배포·운영 절차

| 구분 | 위치 | 비고 |
|---|---|---|
| 개발 | 개발 PC + `ssh dev`(192.168.250.10) PostgreSQL | `develop` 브랜치 |
| 운영 | `ssh prd`(seulgae-lab) Docker Compose | `main` push → CI → 자동 배포 |
| 공개 주소 | `https://seulgae-lab.tail2fcf41.ts.net:10000` | Tailscale Funnel → `127.0.0.1:18086` |

## 개발 환경

DB 준비(1회): [db/create-db.sql](db/create-db.sql) 머리말 참고. 비밀번호 파일은 `%USERPROFILE%\.config\seulgae-tech-blog\`.

```powershell
. .\deploy\dev-env.ps1
cd backend; .\gradlew.bat bootRun            # API 127.0.0.1:8080
cd frontend; npm run dev                      # 화면 localhost:5173 (/api 는 8080 으로 프록시)
cd backend; .\gradlew.bat test dbTest         # 단위·DB 테스트
```

관리자 계정(비밀번호는 콘솔에서 입력):

```powershell
. .\deploy\dev-env.ps1
cd backend; .\gradlew.bat bootJar
java -jar build\libs\techblog.jar --spring.profiles.active=local,create-admin --spring.main.web-application-type=none --admin.username=seulgae --admin.email=me@example.com --admin.name=슬개
```

새 관리자는 `--admin.email`, `--admin.name` 이 필요합니다(이미 있는 아이디는 관리자로 승격하고 비밀번호를 갱신).

글 이전(이미 있는 slug 는 건너뜀, 작성자는 첫 활성 관리자라 관리자 계정을 먼저 만듭니다. md 원본은 저장소의 `backup/posts-md` 에 백업으로만 두며 DB 가 원본입니다):

```powershell
java -jar build\libs\techblog.jar --spring.profiles.active=local,import --spring.main.web-application-type=none --import.dir=..\backup\posts-md
```

## 운영 서버 준비 (1회, `ssh prd`)

저장소를 서버에 받아 둔 위치를 `$SRC` 로 둡니다. (예: `git clone` 후 `SRC=~/seulgae-tech-blog`)

1. DB·역할: 개발과 같은 [db/create-db.sql](db/create-db.sql)을 운영 PostgreSQL 에 실행합니다. 비밀번호는 개발과 다르게 정합니다.
2. 디렉터리·비밀값

   ```bash
   sudo install -d -m 700 /var/lib/seulgae-techblog /var/lib/seulgae-techblog/{control,secrets,state}
   sudo install -m 644 $SRC/deploy/prd/compose.yaml /var/lib/seulgae-techblog/control/compose.yaml
   echo 'TECHBLOG_WEB_PORT=18086' | sudo tee /var/lib/seulgae-techblog/.env >/dev/null
   # 컨테이너 사용자(10001)가 읽을 DB 비밀번호
   read -rsp 'techblog_app: ' P; echo; printf '%s' "$P" | sudo tee /var/lib/seulgae-techblog/secrets/techblog_app.password >/dev/null
   read -rsp 'techblog_migrator: ' P; echo; printf '%s' "$P" | sudo tee /var/lib/seulgae-techblog/secrets/techblog_migrator.password >/dev/null; unset P
   sudo chown 10001:10001 /var/lib/seulgae-techblog/secrets/techblog_*.password
   sudo chmod 400 /var/lib/seulgae-techblog/secrets/techblog_*.password
   sudo chmod 711 /var/lib/seulgae-techblog /var/lib/seulgae-techblog/secrets
   # GHCR 비공개 이미지를 받을 토큰 (read:packages 만 있는 PAT)
   echo seulgae | sudo tee /var/lib/seulgae-techblog/secrets/ghcr-user >/dev/null
   read -rsp 'GHCR token: ' T; echo; printf '%s' "$T" | sudo tee /var/lib/seulgae-techblog/secrets/ghcr-token >/dev/null; unset T
   sudo chmod 600 /var/lib/seulgae-techblog/secrets/ghcr-*
   ```

3. 배포 스크립트·배포 전용 사용자

   ```bash
   sudo install -m 755 $SRC/deploy/prd/apply-release.sh /usr/local/sbin/techblog-apply-release
   sudo install -m 755 $SRC/deploy/prd/ssh-deploy-gateway.sh /usr/local/sbin/techblog-ssh-deploy-gateway
   sudo useradd --system --create-home --shell /bin/bash techblog-deploy
   echo 'techblog-deploy ALL=(root) NOPASSWD: /usr/local/sbin/techblog-apply-release' | sudo tee /etc/sudoers.d/techblog-deploy >/dev/null
   sudo chmod 440 /etc/sudoers.d/techblog-deploy && sudo visudo -c
   ```

   배포 키를 개발 PC 에서 만들고(`ssh-keygen -t ed25519 -f techblog-deploy -C techblog-actions`), 공개키를 강제 명령으로 등록합니다.

   ```bash
   sudo install -d -m 700 -o techblog-deploy -g techblog-deploy ~techblog-deploy/.ssh
   echo 'command="/usr/local/sbin/techblog-ssh-deploy-gateway",restrict <공개키 한 줄>' |
     sudo tee ~techblog-deploy/.ssh/authorized_keys >/dev/null
   sudo chown techblog-deploy: ~techblog-deploy/.ssh/authorized_keys && sudo chmod 600 ~techblog-deploy/.ssh/authorized_keys
   ```

4. 공개: `sudo tailscale funnel --bg --https=10000 http://127.0.0.1:18086` 후 `sudo tailscale funnel status`

## GitHub 설정 (저장소 Settings)

- Environment `production`
  - secrets: `TS_OAUTH_CLIENT_ID`, `TS_AUDIENCE`(오디세이와 같은 Tailscale OAuth 클라이언트에 `tag:techblog-ci` 추가), `DEPLOY_SSH_PRIVATE_KEY`(위 개인키), `DEPLOY_SSH_KNOWN_HOSTS`(`ssh-keyscan seulgae-lab.tail2fcf41.ts.net` 결과)
  - variables: `DEPLOY_ENABLED=true`, `DEPLOY_TARGET=seulgae-lab`, `DEPLOY_HOST=seulgae-lab.tail2fcf41.ts.net`
- Tailscale ACL: `tag:techblog-ci` 가 `seulgae-lab:22` 에 접속할 수 있게 오디세이(`tag:odyssey-ci`) 규칙과 같이 추가

## 릴리스

`develop` 에서 확인 → `develop` → `main` PR 병합 → CI(테스트·이미지 게시) → Deploy 워크플로가 서버에 `deploy <run> <sha>` 요청.

배포 전 확인: 이번 릴리스는 Flyway `V2__members_comments.sql` 이 배포 때 자동 실행되므로, 먼저 테스트 DB 에서 `./gradlew dbTest`(TEST_DB_URL)를 통과시켜 마이그레이션을 검증한 뒤 `main` 에 병합합니다.

첫 배포 뒤 1회(글은 DB 가 원본이며 이미지에 md 를 담지 않으므로 운영의 글 이전은 DB 이전으로 처리합니다):

```bash
cd /var/lib/seulgae-techblog
run() { sudo docker compose --env-file .env --env-file state/current.env -f control/compose.yaml run --rm --no-deps "$@"; }
run -it api --spring.profiles.active=prod,create-admin --spring.main.web-application-type=none --admin.username=seulgae --admin.email=me@example.com --admin.name=슬개
```

배포 실패 후 `state/recovery-required` 가 남으면 원인을 확인하고 지운 뒤 다시 배포합니다.
