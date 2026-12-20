#!/bin/sh
# 仅在首次本机部署运行。禁止覆盖已有私钥，否则旧令牌将无法验证。
set -eu
cd "$(dirname "$0")"
umask 077
mkdir -p .keys
file=.keys/access.pem
if [ -e "$file" ]; then
  echo "已有密钥，未覆盖。" >&2
  exit 1
fi
tmp=$(mktemp .keys/key.XXXXXX)
trap 'rm -f "$tmp"' EXIT
openssl genpkey -algorithm RSA -pkeyopt rsa_keygen_bits:3072 -out "$tmp"
ln "$tmp" "$file"
