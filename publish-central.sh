#!/usr/bin/env bash
set -euo pipefail

central_token=${MAVEN_CENTRAL_TOKEN:?Set MAVEN_CENTRAL_TOKEN to the Central Portal bearer token}
gpg_key_fingerprint=${GPG_KEY_FINGERPRINT:-}
unset MAVEN_CENTRAL_TOKEN

cd -- "$(dirname -- "${BASH_SOURCE[0]}")"

if [[ -t 0 ]]; then
    export GPG_TTY="$(tty)"
fi

signing_args=(-Psigning.gnupg.executable=gpg)
if [[ -n "$gpg_key_fingerprint" ]]; then
    signing_args+=("-Psigning.gnupg.keyName=$gpg_key_fingerprint")
fi

./gradlew clean :niui:check :niui-icons:check centralBundle \
    --no-configuration-cache "${signing_args[@]}"

bundles=(build/distributions/niui-*-central.zip)
if [[ ${#bundles[@]} -ne 1 || ! -f "${bundles[0]}" ]]; then
    printf 'Expected one Maven Central bundle.\n' >&2
    exit 1
fi

printf 'Authorization: Bearer %s\n' "$central_token" |
    curl --silent --show-error --fail-with-body --header @- \
        --form "bundle=@${bundles[0]};type=application/octet-stream" --write-out '\n' \
        'https://central.sonatype.com/api/v1/publisher/upload?publishingType=AUTOMATIC'
