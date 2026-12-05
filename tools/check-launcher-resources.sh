#!/usr/bin/env sh
# Icon resources live exactly once, unqualified.
#
# Resource resolution prefers a qualified variant over the unqualified default, silently.
# That is how the fork's launcher artwork survived a full icon rewrite: a stale
# res/drawable-v24/ic_launcher_foreground.xml beat res/drawable/ic_launcher_foreground.xml
# on every device running API 24 or newer, and five density-qualified ic_stat_notify.png
# files beat the notification vector on every device full stop. Nothing failed; the APK
# simply shipped the old mark. Fail loudly here instead.

set -eu

CANONICAL_DIR=app/src/main/res/drawable
status=0

for name in ic_launcher_foreground ic_launcher_monochrome ic_splash_icon ic_stat_notify; do
    if [ ! -f "${CANONICAL_DIR}/${name}.xml" ]; then
        echo "::error::${CANONICAL_DIR}/${name}.xml is missing"
        status=1
        continue
    fi

    stray=$(find app/src/main/res -type f -name "${name}*" ! -path "*/res/drawable/*" | sort)
    if [ -n "$stray" ]; then
        echo "::error::${name} has qualified variants that override ${CANONICAL_DIR}/${name}.xml:"
        printf '%s\n' "$stray"
        status=1
    fi
done

# The adaptive icon foreground and background are the only two drawables the launcher
# masks; a bitmap layer beside them would win on some densities.
for layer in ic_launcher_foreground ic_launcher_background; do
    raster=$(find app/src/main/res -type f \( -name "${layer}.png" -o -name "${layer}.webp" \) | sort)
    if [ -n "$raster" ]; then
        echo "::error::${layer} has raster layers that shadow the vector:"
        printf '%s\n' "$raster"
        status=1
    fi
done

exit "$status"
