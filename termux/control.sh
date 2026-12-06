#!/data/data/com.termux/files/usr/bin/bash
set -u
BASE="$HOME/lanweb"
WEB="$BASE/website"
DATA="$BASE/data"
LOG="$BASE/runtime.log"
mkdir -p "$WEB" "$DATA"

case "${1:-}" in
  install)
    pkg update -y && pkg install -y php mariadb
    ;;
  php-start)
    pkill -f "php -S 127.0.0.1:8001" 2>/dev/null || true
    nohup php -S 127.0.0.1:8001 -t "$WEB" >> "$LOG" 2>&1 </dev/null &
    echo "PHP server start requested" >> "$LOG"
    ;;
  php-stop)
    pkill -f "php -S 127.0.0.1:8001" 2>/dev/null || true
    echo "PHP server stopped" >> "$LOG"
    ;;
  db-start)
    if [ ! -d "$DATA/mysql" ]; then
      mariadb-install-db --datadir="$DATA" --auth-root-authentication-method=normal >> "$LOG" 2>&1
    fi
    pkill -f "mariadbd.*$DATA" 2>/dev/null || true
    nohup mariadbd --datadir="$DATA" --socket="$DATA/mysql.sock" \
      --pid-file="$DATA/mysql.pid" --bind-address=127.0.0.1 --port=3306 \
      --user="$(id -un)" >> "$LOG" 2>&1 </dev/null &
    echo "MariaDB start requested" >> "$LOG"
    ;;
  db-stop)
    if [ -S "$DATA/mysql.sock" ]; then
      mariadb-admin --socket="$DATA/mysql.sock" -u root shutdown || true
    fi
    pkill -f "mariadbd.*$DATA" 2>/dev/null || true
    echo "MariaDB stopped" >> "$LOG"
    ;;
  *)
    echo "Usage: $0 {install|php-start|php-stop|db-start|db-stop}"
    exit 2
    ;;
esac
