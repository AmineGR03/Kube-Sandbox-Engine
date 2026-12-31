#!/bin/sh
# Writes the sandbox address on the pull request, in one comment that is updated each time.
# Needs: GITHUB_REPOSITORY, GITHUB_TOKEN, CHANGE_ID, TAG
set -eu

marker='<!-- kube-sandbox -->'
api="https://api.github.com/repos/$GITHUB_REPOSITORY"

github() {
  curl -sf -H "Authorization: Bearer $GITHUB_TOKEN" -H "Accept: application/vnd.github+json" "$@"
}

body=$(jq -n --arg text "$marker
**Sandbox ready:** http://pr-$CHANGE_ID.sandbox.localhost

Running commit $TAG. It is updated by each new commit and deleted when this pull request closes." '{body: $text}')

comment=$(github "$api/issues/$CHANGE_ID/comments?per_page=100" |
  jq -r --arg marker "$marker" 'map(select(.body | startswith($marker)))[0].id // empty')

if [ -n "$comment" ]; then
  github -X PATCH -d "$body" "$api/issues/comments/$comment" >/dev/null
else
  github -X POST -d "$body" "$api/issues/$CHANGE_ID/comments" >/dev/null
fi
