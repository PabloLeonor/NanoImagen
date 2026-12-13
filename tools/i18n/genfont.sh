#!/bin/sh
# Regenera src/nanoimagen/gfx/FontDataExtra.java con todos los caracteres de las traducciones (más los nombres de los
# idiomas, el latín acentuado y el cirílico básico). Hace falta Java 11+ y las fuentes Inter y Noto Sans CJK instaladas.
set -e
cd "$(dirname "$0")/../.."
python3 - <<'PY'
import glob
chars = set('©•·Русский中文日本語Français' + 'ЁёÀÁÂÃÄÅÆÇÈÉÊËÌÍÎÏÐÑÒÓÔÕÖØÙÚÛÜÝÞßàáâãäåæçèéêëìíîïðñòóôõöøùúûüýþÿ')
chars |= {chr(c) for c in range(0x410, 0x450)}
for f in glob.glob('tools/i18n/*.tsv'):
    if f.endswith('catalog.tsv'): continue
    for line in open(f, encoding='utf-8'):
        chars |= set(line.split('\t', 1)[-1])
open('/tmp/nano-chars.txt', 'w', encoding='utf-8').write(''.join(sorted(chars)))
PY
java -Djava.awt.headless=true tools/FontGenExtra.java /tmp/nano-chars.txt src/nanoimagen/gfx/FontDataExtra.java 12
