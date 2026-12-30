#!/bin/sh
# sh build.sh "<Geyser-Velocity.jar of the proxy>:<velocity.jar>" <out folder>   (; instead of : on Windows)
set -e
here=$(cd "$(dirname "$0")" && pwd); tmp=$(mktemp -d)
javac --release 21 -proc:none -cp "$1" -d "$tmp" "$here/XmasModels.java"
cp "$here/extension.yml" "$tmp/"
jar cf "$2/XmasModels.jar" -C "$tmp" .
rm -r "$tmp"
