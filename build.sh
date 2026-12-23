#!/bin/bash
# Build GangCity.jar untuk J2ME Loader.
# Butuh: JDK 8 (javac), dan toolkit Java ME (mis. WTK 2.5.2) yang berisi
# cldcapi11.jar, midpapi20.jar, dan preverify. Atur path di bawah bila beda.

set -e

WTK="${WTK:-$HOME/wtk}"
CLDC="${CLDC:-$WTK/lib/cldcapi11.jar}"
MIDP="${MIDP:-$WTK/lib/midpapi20.jar}"
PREVERIFY="${PREVERIFY:-$WTK/bin/preverify}"

rm -rf build
mkdir -p build/classes build/pre

echo "==> Compile"
javac -source 1.8 -target 1.8 -bootclasspath "$CLDC:$MIDP" -d build/classes src/*.java

echo "==> Preverify"
"$PREVERIFY" -classpath "$CLDC:$MIDP" -d build/pre build/classes

echo "==> Salin resource"
cp -r res/* build/pre/

echo "==> Jar"
jar cfm build/GangCity.jar MANIFEST.MF -C build/pre .

echo "Selesai: build/GangCity.jar"
