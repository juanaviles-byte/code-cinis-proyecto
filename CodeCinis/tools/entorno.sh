#!/bin/bash
# . tools/entorno.sh   Lo cargan armar.sh y pruebas.sh; no se corre solo. Deja en PY un Python 3 que de verdad funciona y, en Windows, arregla Java.
PY=
prueba_python() { [ -n "$1" ] && "$1" -I -c 'import sys; sys.exit(sys.version_info[0] != 3)' > /dev/null 2>&1 < /dev/null; }
# En Windows, python3 y python suelen ser accesos a la tienda que no corren nada: se prueba cada uno, no basta con que exista.
while IFS= read -r p; do prueba_python "$p" && { PY=$p; break; }; done < <(type -aP python3 python; ls -d "$(cygpath -u "$LOCALAPPDATA" 2>/dev/null)"/Programs/Python/Python3*/python.exe 2>/dev/null)
case $(uname -s) in MINGW*|MSYS*|CYGWIN*)
  # Si la orden sale de una aplicacion empaquetada (la de Claude), Java no puede abrir sus enchufes en AppData y Gradle muere con
  # «Unable to establish loopback connection». Van en ~/.gradle, que Gradle usa igual.
  case "$JAVA_TOOL_OPTIONS" in *jdk.net.unixdomain.tmpdir*) ;; *)
    mkdir -p "$HOME/.gradle"; export JAVA_TOOL_OPTIONS="${JAVA_TOOL_OPTIONS:+$JAVA_TOOL_OPTIONS }\"-Djdk.net.unixdomain.tmpdir=$(cygpath -m "$HOME/.gradle")\"";;
  esac;;
esac
