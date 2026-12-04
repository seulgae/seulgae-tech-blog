#!/bin/bash
# techblog-deploy 사용자의 authorized_keys 강제 명령. "deploy <CI 실행 ID> <커밋 SHA>" 만 받는다.
set -euo pipefail

request=${SSH_ORIGINAL_COMMAND:-}
if [[ ! $request =~ ^deploy\ ([1-9][0-9]*)\ ([0-9a-f]{40})$ ]]; then
    echo 'Expected deploy followed by a run ID and commit SHA.' >&2
    exit 2
fi

exec sudo -n -- /usr/local/sbin/techblog-apply-release "${BASH_REMATCH[1]}" "${BASH_REMATCH[2]}"
