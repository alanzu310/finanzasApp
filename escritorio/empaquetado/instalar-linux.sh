#!/usr/bin/env bash
# Crea "Mis Finanzas" con su icono en Linux y deja un acceso en el menú de aplicaciones.
# Requisito: JDK 17 o superior (javac, jar y jpackage). Uso: bash escritorio/empaquetado/instalar-linux.sh
set -euo pipefail
cd "$(dirname "$0")/.."

echo "[1/3] Compilando..."
rm -rf build && mkdir -p build/clases build/entrada
javac -encoding UTF-8 -d build/clases $(find src/main/java -name "*.java")
jar --create --file build/entrada/MisFinanzas.jar --main-class finanzas.Main -C build/clases . -C src/main/resources .

echo "[2/3] Empaquetando con el icono..."
jpackage --type app-image --name "Mis Finanzas" --app-version 1.0.0 \
    --input build/entrada --main-jar MisFinanzas.jar --main-class finanzas.Main \
    --icon empaquetado/icono.png --dest build/salida

echo "[3/3] Instalando en ~/.local/opt/mis-finanzas..."
destino="$HOME/.local/opt/mis-finanzas"
rm -rf "$destino" && mkdir -p "$destino" "$HOME/.local/share/applications"
cp -r "build/salida/Mis Finanzas/." "$destino/"
cat > "$HOME/.local/share/applications/mis-finanzas.desktop" <<EOF2
[Desktop Entry]
Type=Application
Name=Mis Finanzas
Exec="$destino/bin/Mis Finanzas"
Icon=$destino/lib/Mis Finanzas.png
Categories=Office;Finance;
EOF2
echo "Listo: busca «Mis Finanzas» en el menú de aplicaciones."
