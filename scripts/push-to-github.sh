#!/usr/bin/env bash
# 用法：
#   TOKEN=ghp_xxx OWNER=你的用户名 REPO=AC4Launcher bash push-to-github.sh
# 说明：需要 Personal Access Token（勾选 repo 权限）
set -e
TOKEN=${TOKEN:?需要 TOKEN 环境变量}
OWNER=${OWNER:?需要 OWNER 环境变量}
REPO=${REPO:-AC4Launcher}
DESC=${DESC:-"AC4 Black Flag Android launcher (no game assets)"}

echo "[1/4] 创建仓库（已存在则忽略）"
curl -sS -X POST https://api.github.com/user/repos \
  -H "Authorization: token $TOKEN" \
  -H "Accept: application/vnd.github+json" \
  -d "{\"name\":\"$REPO\",\"description\":\"$DESC\",\"private\":false}" \
  -o /tmp/repo.json -w "  HTTP %{http_code}\n" || true

echo "[2/4] 配置远程"
git init -q 2>/dev/null || true
git add -A
git -c user.name="$OWNER" -c user.email="$OWNER@users.noreply.github.com" \
    commit -q -m "Initial commit: AC4 launcher" || echo "  （没有新改动）"
git branch -M main
git remote remove origin 2>/dev/null || true
git remote add origin "https://$OWNER:$TOKEN@github.com/$OWNER/$REPO.git"

echo "[3/4] 推送"
git push -u origin main

echo "[4/4] 完成: https://github.com/$OWNER/$REPO"
