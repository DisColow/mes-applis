#!/usr/bin/env bash
# Compile pour Android les outils dont Clap a besoin :
#   - FFmpeg et FFprobe (avec x264, libvpx/VP9, Opus, LAME/MP3 et FreeType pour les textes),
#   - whisper-cli (whisper.cpp, sous-titres automatiques).
#
#   build.sh <abi> <dossier de sortie>        abi : arm64-v8a (téléphones) ou x86_64 (émulateur)
#
# Il faut ANDROID_NDK_HOME (NDK r26 ou plus), nasm, pkg-config, cmake, autotools-dev.
# Les programmes sont rangés sous des noms en lib*.so : c'est la seule façon pour une appli
# Android de lancer un programme (Android ne les exécute que depuis le dossier des
# bibliothèques natives de l'appli).
set -euo pipefail

ABI=${1:?abi}
OUT=$(realpath -m "${2:?dossier de sortie}")
API=29
NDK=${ANDROID_NDK_HOME:?ANDROID_NDK_HOME non réglé}
WORK=$(realpath -m "${WORK:-natif-$ABI}")
JOBS=$(nproc)

FFMPEG_TAG=n8.1.4
X264_BRANCH=stable
VPX_TAG=v1.17.0
OPUS_TAG=v1.5.2
LAME_VER=3.100
FREETYPE_TAG=VER-2-14-3
WHISPER_TAG=v1.9.6

case "$ABI" in
  arm64-v8a) TRIPLE=aarch64-linux-android; ARCH=aarch64; VPX_TARGET=arm64-android-gcc ;;
  x86_64)    TRIPLE=x86_64-linux-android;  ARCH=x86_64;  VPX_TARGET=x86_64-android-gcc ;;
  *) echo "ABI inconnue : $ABI" >&2; exit 1 ;;
esac

TC=$NDK/toolchains/llvm/prebuilt/linux-x86_64
export PATH=$TC/bin:$PATH
export CC=$TC/bin/${TRIPLE}${API}-clang
export CXX=$TC/bin/${TRIPLE}${API}-clang++
export AR=llvm-ar RANLIB=llvm-ranlib STRIP=llvm-strip NM=llvm-nm
PREFIX=$WORK/prefix
export PKG_CONFIG_PATH=$PREFIX/lib/pkgconfig PKG_CONFIG_LIBDIR=$PREFIX/lib/pkgconfig
CMAKE_ANDROID=(-DCMAKE_TOOLCHAIN_FILE="$NDK/build/cmake/android.toolchain.cmake" -DANDROID_ABI="$ABI"
  -DANDROID_PLATFORM="android-$API" -DANDROID_STL=c++_static -DCMAKE_BUILD_TYPE=Release
  -DCMAKE_INSTALL_PREFIX="$PREFIX" -DCMAKE_INSTALL_LIBDIR=lib -DCMAKE_POSITION_INDEPENDENT_CODE=ON
  -DBUILD_SHARED_LIBS=OFF)

mkdir -p "$WORK/src" "$PREFIX" "$OUT"
cd "$WORK/src"
step() { echo; echo "=== $* ($(date +%T))"; }
fetch() {  # fetch <dossier> <dépôt> <tag ou branche>
  [ -d "$1" ] || git clone -q --depth 1 -b "$3" "$2" "$1"
}

step "x264"
fetch x264 https://github.com/mirror/x264.git "$X264_BRANCH"
(cd x264 && ./configure --prefix="$PREFIX" --host="$TRIPLE" --cross-prefix="$TC/bin/llvm-" \
  --enable-static --enable-pic --disable-cli --disable-opencl \
  && make -j"$JOBS" && make install)

step "libvpx (VP9)"
fetch libvpx https://github.com/webmproject/libvpx.git "$VPX_TAG"
VPX_AS=()
[ "$ARCH" = x86_64 ] && VPX_AS=(--as=nasm)
(cd libvpx && LD="$CC" ./configure --prefix="$PREFIX" --target="$VPX_TARGET" "${VPX_AS[@]}" \
  --disable-examples --disable-tools --disable-docs --disable-unit-tests --enable-pic \
  --enable-vp8 --enable-vp9 --disable-webm-io --disable-libyuv --enable-runtime-cpu-detect \
  && make -j"$JOBS" && make install)
# Les bibliothèques d'Android n'ont pas de libpthread séparée (tout est dans libc).
sed -i 's/-lpthread//g' "$PREFIX/lib/pkgconfig/vpx.pc"

step "Opus"
fetch opus https://github.com/xiph/opus.git "$OPUS_TAG"
cmake -S opus -B opus-build "${CMAKE_ANDROID[@]}" -DOPUS_BUILD_PROGRAMS=OFF -DOPUS_BUILD_TESTING=OFF \
  -DBUILD_TESTING=OFF > /dev/null
cmake --build opus-build -j"$JOBS" --target install > /dev/null

step "LAME (MP3)"
if [ ! -d "lame-$LAME_VER" ]; then
  for i in 1 2 3 4; do
    curl -fsSL --retry 3 -o lame.tgz "https://downloads.sourceforge.net/project/lame/lame/$LAME_VER/lame-$LAME_VER.tar.gz" && break
    sleep $((i * 10))
  done
  tar xzf lame.tgz
fi
cp /usr/share/misc/config.sub /usr/share/misc/config.guess "lame-$LAME_VER/" 2>/dev/null || true
(cd "lame-$LAME_VER" && ./configure --host="$TRIPLE" --prefix="$PREFIX" --disable-shared --enable-static \
  --with-pic --disable-frontend --disable-gtktest --disable-analyzer-hooks > /dev/null \
  && make -j"$JOBS" > /dev/null && make install > /dev/null)

step "FreeType"
fetch freetype https://github.com/freetype/freetype.git "$FREETYPE_TAG"
cmake -S freetype -B freetype-build "${CMAKE_ANDROID[@]}" -DFT_DISABLE_ZLIB=ON -DFT_DISABLE_BZIP2=ON \
  -DFT_DISABLE_PNG=ON -DFT_DISABLE_HARFBUZZ=ON -DFT_DISABLE_BROTLI=ON > /dev/null
cmake --build freetype-build -j"$JOBS" --target install > /dev/null

step "FFmpeg"
fetch ffmpeg https://github.com/FFmpeg/FFmpeg.git "$FFMPEG_TAG"
FF_ASM=()
[ "$ARCH" = x86_64 ] && FF_ASM=(--x86asmexe=nasm)
(cd ffmpeg && ./configure --prefix="$PREFIX" --target-os=android --arch="$ARCH" --enable-cross-compile \
  --cc="$CC" --cxx="$CXX" --ar=llvm-ar --ranlib=llvm-ranlib --nm=llvm-nm --strip=llvm-strip \
  --pkg-config=pkg-config --pkg-config-flags=--static "${FF_ASM[@]}" \
  --enable-gpl --enable-version3 --enable-shared --disable-static --enable-pic \
  --enable-libx264 --enable-libvpx --enable-libopus --enable-libmp3lame --enable-libfreetype \
  --disable-ffplay --disable-doc --disable-debug --disable-vulkan --disable-avdevice \
  --extra-cflags="-I$PREFIX/include" --extra-ldflags="-L$PREFIX/lib" \
  || { tail -60 ffbuild/config.log; exit 1; })
(cd ffmpeg && make -j"$JOBS" > /dev/null && make install > /dev/null)

step "whisper.cpp"
fetch whisper https://github.com/ggml-org/whisper.cpp.git "$WHISPER_TAG"
cmake -S whisper -B whisper-build "${CMAKE_ANDROID[@]}" -DWHISPER_BUILD_TESTS=OFF \
  -DWHISPER_BUILD_EXAMPLES=ON -DWHISPER_BUILD_SERVER=OFF -DWHISPER_SDL2=OFF -DWHISPER_CURL=OFF \
  -DGGML_OPENMP=OFF -DGGML_NATIVE=OFF > /dev/null
cmake --build whisper-build -j"$JOBS" --target whisper-cli > /dev/null

step "Rangement dans $OUT"
rm -rf "$OUT"; mkdir -p "$OUT"
cp "$PREFIX/bin/ffmpeg" "$OUT/libffmpeg.so"
cp "$PREFIX/bin/ffprobe" "$OUT/libffprobe.so"
for f in "$PREFIX"/lib/lib{avcodec,avformat,avfilter,avutil,swscale,swresample,postproc}.so; do
  [ -f "$f" ] && cp "$f" "$OUT/"
done
cp whisper-build/bin/whisper-cli "$OUT/libwhisper-cli.so"
llvm-strip --strip-unneeded "$OUT"/*.so
ls -la "$OUT"
for f in "$OUT"/*.so; do
  echo "$(basename "$f") : $(llvm-readelf -d "$f" | grep NEEDED | sed 's/.*\[\(.*\)\]/\1/' | tr '\n' ' ')"
done
