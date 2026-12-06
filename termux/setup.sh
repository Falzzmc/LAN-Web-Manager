#!/data/data/com.termux/files/usr/bin/bash
set -e
pkg update -y
pkg install -y php mariadb
mkdir -p "$HOME/lanweb/website" "$HOME/lanweb/data"
if [ ! -f "$HOME/lanweb/website/index.html" ]; then
  printf '<h1>LAN Web Manager v2.1</h1>' > "$HOME/lanweb/website/index.html"
fi
echo "Runtime PHP dan MariaDB terpasang."
echo "Salin control.sh ke ~/lanweb/control.sh lalu: chmod +x ~/lanweb/control.sh"
