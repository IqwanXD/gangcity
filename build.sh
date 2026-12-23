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
javac -source 1.4 -target 1.4 -bootclasspath "$CLDC:$MIDP" -d build/classes src/*.java

echo "==> Preverify"
if [ -x "$PREVERIFY" ] && "$PREVERIFY" -classpath "$CLDC:$MIDP" -d build/pre build/classes; then
  :
elif command -v proguard >/dev/null 2>&1; then
  proguard \
    -injars build/classes \
    -outjars build/pre.jar \
    -libraryjars "$CLDC" \
    -libraryjars "$MIDP" \
    -dontshrink \
    -dontoptimize \
    -dontobfuscate \
    -microedition \
    -keep 'public class * extends javax.microedition.midlet.MIDlet'
  rm -rf build/pre
  mkdir -p build/pre
  unzip -q build/pre.jar -d build/pre
else
  echo "Error: preverify tool not found (PREVERIFY='$PREVERIFY', proguard unavailable)" >&2
  exit 1
fi

echo "==> Salin resource"
cp -r res/* build/pre/

echo "==> Jar"
jar cfm build/GangCity.jar MANIFEST.MF -C build/pre .

echo "Selesai: build/GangCity.jar"
