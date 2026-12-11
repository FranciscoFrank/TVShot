#!/bin/bash
# Завантажує фото з manifest.tsv (акцент, id, photo-path, автор) у <акцент>/<id>.jpg, 1920 px.
cd "$(dirname "$0")"
while IFS=$'\t' read -r acc id path _; do
  [ -z "$id" ] && continue
  f="$acc/$id.jpg"; [ -s "$f" ] && continue
  mkdir -p "$acc"
  curl -sSL -o "$f" "https://images.unsplash.com/$path?ixlib=rb-4.1.0&q=85&fm=jpg&crop=entropy&cs=srgb&w=1920&h=1080&fit=crop" || echo "fail $id"
done < manifest.tsv
