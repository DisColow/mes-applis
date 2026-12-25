#!/usr/bin/env bash
# Compile pour Android les outils dont Clap a besoin :
#   - FFmpeg et FFprobe (avec x264, libvpx/VP9, Opus, LAME/MP3 et FreeType pour les textes),
#   - whisper-cli (whisper.cpp, sous-titres automatiques).
#
#   build.sh <abi> <dossier de sortie>        abi : arm64-v8a (téléphones) ou x86_64 (émulateur)
#
# Il faut ANDROID_NDK_HOME (NDK r26 ou plus), nasm, pkg-config, cmake, meson, ninja, autotools-dev.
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
HARFBUZZ_TAG=15.2.0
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

# HarfBuzz : depuis FFmpeg 6.1, le filtre drawtext (titres et sous-titres) en a besoin.
step "HarfBuzz"
fetch harfbuzz https://github.com/harfbuzz/harfbuzz.git "$HARFBUZZ_TAG"
cat > meson-android.txt <<EOT
[binaries]
c = '$CC'
cpp = '$CXX'
ar = 'llvm-ar'
strip = 'llvm-strip'
pkg-config = 'pkg-config'
[properties]
pkg_config_libdir = ['$PREFIX/lib/pkgconfig']
[host_machine]
system = 'android'
cpu_family = '$ARCH'
cpu = '$ARCH'
endian = 'little'
EOT
rm -rf harfbuzz-build
meson setup harfbuzz-build harfbuzz --cross-file meson-android.txt --prefix="$PREFIX" --libdir=lib \
  --buildtype=release --default-library=static --wrap-mode=nofallback -Dfreetype=enabled \
  -Dglib=disabled -Dgobject=disabled -Dcairo=disabled -Dchafa=disabled -Dicu=disabled \
  -Dgraphite=disabled -Dpng=disabled -Dzlib=disabled -Dtests=disabled -Dintrospection=disabled \
  -Ddocs=disabled -Dutilities=disabled -Dbenchmark=disabled -Dsubset=disabled > /dev/null \
  || { cat harfbuzz-build/meson-logs/meson-log.txt | tail -60; exit 1; }
ninja -C harfbuzz-build install > /dev/null

step "FFmpeg"
fetch ffmpeg https://github.com/FFmpeg/FFmpeg.git "$FFMPEG_TAG"
FF_ASM=()
[ "$ARCH" = x86_64 ] && FF_ASM=(--x86asmexe=nasm)
(cd ffmpeg && ./configure --prefix="$PREFIX" --target-os=android --arch="$ARCH" --enable-cross-compile \
  --cc="$CC" --cxx="$CXX" --ar=llvm-ar --ranlib=llvm-ranlib --nm=llvm-nm --strip=llvm-strip \
  --pkg-config=pkg-config --pkg-config-flags=--static "${FF_ASM[@]}" \
  --enable-gpl --enable-version3 --enable-shared --disable-static --enable-pic \
  --enable-libx264 --enable-libvpx --enable-libopus --enable-libmp3lame --enable-libfreetype --enable-libharfbuzz \
  --disable-ffplay --disable-doc --disable-debug --disable-vulkan --disable-avdevice \
  --extra-cflags="-I$PREFIX/include" --extra-ldflags="-L$PREFIX/lib" --extra-libs="-lc++_static -lc++abi" \
  || { tail -60 ffbuild/config.log; exit 1; })
(cd ffmpeg && make -j"$JOBS" > /dev/null && make install > /dev/null)

step "whisper.cpp"
fetch whisper https://github.com/ggml-org/whisper.cpp.git "$WHISPER_TAG"
# Le détecteur de voix (minuscule) tourne toujours sur 4 fils dans whisper.cpp : sur un appareil
# à peu de cœurs, ils se bloquent entre eux (mesuré sur 2 cœurs : 113 s au lieu de 0,02 s).
# Un seul fil est le plus rapide partout.
VAD_LIGNE='struct whisper_vad_context_params vad_ctx_params = whisper_vad_default_context_params();'
if ! grep -q "Clap : un fil" whisper/src/whisper.cpp; then
  [ "$(grep -cF "$VAD_LIGNE" whisper/src/whisper.cpp)" = 1 ] || { echo "Correctif du détecteur de voix : ligne introuvable"; exit 1; }
  sed -i "s/$VAD_LIGNE/& vad_ctx_params.n_threads = 1;  \/\/ Clap : un fil/" whisper/src/whisper.cpp
fi
# Deux versions sur arm64 : une pour tous les processeurs, une rapide (calcul en demi-précision
# et produit scalaire 8 bits) pour ceux d'après 2018-2019 ; Clap choisit au lancement.
WHISPER_X86=()
whisper_build() {  # whisper_build <dossier> [architecture ARM]
  cmake -S whisper -B "$1" "${CMAKE_ANDROID[@]}" -DWHISPER_BUILD_TESTS=OFF \
    -DWHISPER_BUILD_EXAMPLES=ON -DWHISPER_BUILD_SERVER=OFF -DWHISPER_SDL2=OFF -DWHISPER_CURL=OFF \
    -DGGML_OPENMP=OFF -DGGML_NATIVE=OFF ${2:+-DGGML_CPU_ARM_ARCH=$2} "${WHISPER_X86[@]}" > /dev/null
  cmake --build "$1" -j"$JOBS" --target whisper-cli > /dev/null
}
if [ "$ARCH" = aarch64 ]; then
  whisper_build whisper-build
  whisper_build whisper-build-rapide armv8.2-a+dotprod+fp16
else
  # x86_64 ne sert qu'à l'émulateur de test : sans AVX2, le détecteur de voix y est très lent.
  WHISPER_X86=(-DGGML_SSE42=ON -DGGML_AVX=ON -DGGML_AVX2=ON -DGGML_FMA=ON -DGGML_F16C=ON -DGGML_BMI2=ON)
  whisper_build whisper-build
fi

step "Rangement dans $OUT"
rm -rf "$OUT"; mkdir -p "$OUT"
cp "$PREFIX/bin/ffmpeg" "$OUT/libffmpeg.so"
cp "$PREFIX/bin/ffprobe" "$OUT/libffprobe.so"
for f in "$PREFIX"/lib/lib{avcodec,avformat,avfilter,avutil,swscale,swresample,postproc}.so; do
  [ -f "$f" ] && cp "$f" "$OUT/"
done
cp whisper-build/bin/whisper-cli "$OUT/libwhisper-cli.so"
[ -f whisper-build-rapide/bin/whisper-cli ] && cp whisper-build-rapide/bin/whisper-cli "$OUT/libwhisper-cli-rapide.so"
llvm-strip --strip-unneeded "$OUT"/*.so
ls -la "$OUT"
for f in "$OUT"/*.so; do
  echo "$(basename "$f") : $(llvm-readelf -d "$f" | grep NEEDED | sed 's/.*\[\(.*\)\]/\1/' | tr '\n' ' ')"
done
