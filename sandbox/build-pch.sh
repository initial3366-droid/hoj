#!/bin/sh
# Use the runner's own headers, language mode and optimization level.
set -eu
root=${PCH_ROOT:-/usr/local/hoj-pch}
build() {
    compiler=$1 standard=$2 name=$3
    shift 3
    dir="$root/$name"
    mkdir -p "$dir/bits"
    set -- -DONLINE_JUDGE "$@" -w -fmax-errors=1 "-std=$standard"
    header=$(printf '#include <bits/stdc++.h>\n' | "$compiler" "$@" -E -H -x c++ - 2>&1 >/dev/null |
        awk '$1=="." && $2~/\/bits\/stdc\+\+\.h$/ {print $2;exit}')
    test -f "$header"
    "$compiler" "$@" -c -x c++-header "$header" -o "$dir/bits/stdc++.h.gch"
    printf '#include <bits/stdc++.h>\nint main(){return 0;}\n' |
        "$compiler" "$@" -isystem "$dir" -H -x c++ - -fsyntax-only 2>"$dir/check"
    grep -F "! $dir/bits/stdc++.h.gch" "$dir/check"
    rm "$dir/check"
}
for version in 14 17 20 23; do
    compiler=${CXX:-/usr/bin/g++}
    standard=c++$version
    if [ "$version" = 20 ]; then standard=c++2a; fi
    if [ "$version" = 23 ]; then
        compiler=${CXX23:-/usr/local/hoj-gcc14/bin/hoj-g++}
        if [ ! -x "$compiler" ]; then echo "No C++23 toolchain in this runner" >&2; continue; fi
    fi
    build "$compiler" "$standard" "cpp$version"
    build "$compiler" "$standard" "cpp$version-o2" -O2
done

# Seed only public standard packages. Each submission gets a private writable copy.
if [ -x /usr/bin/go ]; then
    GOCACHE=/usr/local/hoj-go-cache GOPATH=/tmp/hoj-empty-go /usr/bin/go build -p 2 fmt bufio os math sort strings strconv io bytes
fi
