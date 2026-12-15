#!/usr/bin/env bash
# Генерує CHANGELOG.md з Conventional Commits (LN-17.1).
#
#   scripts/changelog.sh            # переписати CHANGELOG.md
#   scripts/changelog.sh --stdout   # лише вивести
#
# Розділи: кожен тег vX.Y.Z і зверху коміти після останнього тегу під поточною версією
# з app/build.gradle.kts. Після релізу постав тег: git tag -s v1.0.0 && git push --tags.
# У changelog ідуть feat, fix, perf, refactor, build; docs/style/test/ci/chore пропускаються.
set -euo pipefail

cd "$(dirname "$0")/.."

version="$(sed -nE 's/^val tvshotVersionName = "([0-9.]+)"/\1/p' app/build.gradle.kts)"
if [[ -z "$version" ]]; then
  echo "Помилка: не знайдено tvshotVersionName у app/build.gradle.kts" >&2
  exit 1
fi

# section <заголовок> <діапазон git log>
section() {
  local title="$1" range="$2" type heading lines
  echo "## $title"
  echo
  for type in feat fix perf refactor build; do
    case "$type" in
      feat) heading="Нове" ;;
      fix) heading="Виправлено" ;;
      perf) heading="Швидкодія" ;;
      refactor) heading="Рефакторинг" ;;
      build) heading="Збірка" ;;
    esac
    # «feat(home): add X» → «- **home:** add X»; без scope → «- add X». Від старих до нових.
    lines="$(git log --no-merges --reverse --format='%s' "$range" |
      sed -nE "s/^${type}\(([a-z0-9-]+)\)!?: (.*)$/- **\1:** \2/p; s/^${type}!?: (.*)$/- \1/p" | awk '!seen[$0]++')"
    if [[ -n "$lines" ]]; then
      echo "### $heading"
      echo
      echo "$lines"
      echo
    fi
  done
}

render() {
  local tags=() prev="" date i
  echo "# Changelog"
  echo
  echo "Генерується \`scripts/changelog.sh\` з історії комітів; вручну не редагувати."
  echo

  mapfile -t tags < <(git tag --list 'v[0-9]*' --sort=-version:refname)
  local latest="${tags[0]:-}"

  # Коміти після останнього тегу (або вся історія, якщо тегів ще немає).
  if [[ -z "$latest" || "v$version" != "$latest" ]]; then
    if [[ -n "$latest" ]]; then
      if [[ -n "$(git log --no-merges --format=%h "$latest..HEAD")" ]]; then
        section "$version (не випущено)" "$latest..HEAD"
      fi
    else
      section "$version — $(date +%F)" "HEAD"
    fi
  fi

  for ((i = 0; i < ${#tags[@]}; i++)); do
    prev="${tags[i + 1]:-}"
    date="$(git log -1 --format=%as "${tags[i]}")"
    if [[ -n "$prev" ]]; then
      section "${tags[i]#v} — $date" "$prev..${tags[i]}"
    else
      section "${tags[i]#v} — $date" "${tags[i]}"
    fi
  done
}

if [[ "${1:-}" == "--stdout" ]]; then
  render
else
  render >CHANGELOG.md
  echo "CHANGELOG.md: $(grep -c '^- ' CHANGELOG.md) записів, версія $version"
fi
