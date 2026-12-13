#!/usr/bin/env python3
"""Genera src/nanoimagen/i18n/Tr_xx.java a partir de tools/i18n/xx.tsv (clave en español <TAB> traducción).
Uso: python3 tools/i18n/gen.py   (desde la carpeta del proyecto). También comprueba que no falte nada."""
import os, re, sys
here = os.path.dirname(os.path.abspath(__file__))
root = os.path.dirname(os.path.dirname(here))
out = os.path.join(root, 'src', 'nanoimagen', 'i18n')
def unesc(s):
    r = []; i = 0
    while i < len(s):
        if s[i] == '\\' and i + 1 < len(s):
            r.append({'n': '\n', 't': '\t', '\\': '\\'}.get(s[i + 1], s[i + 1])); i += 2
        else:
            r.append(s[i]); i += 1
    return ''.join(r)
def jstr(s):
    o = []
    for ch in s:
        if ch == '"': o.append('\\"')
        elif ch == '\\': o.append('\\\\')
        elif ch == '\n': o.append('\\n')
        elif ord(ch) < 32: o.append('\\u%04x' % ord(ch))
        else: o.append(ch)
    return '"' + ''.join(o) + '"'
keys = [l.rstrip('\n').split('\t')[0] for l in open(os.path.join(here, 'catalog.tsv'), encoding='utf-8')]
ph = lambda s: sorted(re.findall(r'\{\d\}', s))
bad = 0
for code in 'en tl fr ru zh ja it de da'.split():
    lines = [l.rstrip('\n') for l in open(os.path.join(here, code + '.tsv'), encoding='utf-8')]
    if len(lines) != len(keys): print(code, 'líneas', len(lines), '!=', len(keys)); bad += 1; continue
    rows = []
    for k, l in zip(keys, lines):
        a, _, b = l.partition('\t')
        if a != k: print(code, 'clave distinta:', k, '|', a); bad += 1
        if ph(unesc(k)) != ph(unesc(b)): print(code, 'marcadores:', k, '|', b); bad += 1
        if not b.strip(): print(code, 'vacío:', k); bad += 1
        rows.append((unesc(k), unesc(b)))
    body = ''.join('        %s, %s,\n' % (jstr(k), jstr(v)) for k, v in rows)
    open(os.path.join(out, 'Tr_%s.java' % code), 'w', encoding='utf-8').write(
        'package nanoimagen.i18n;\n\n/** Traducciones al idioma "%s" (generado por tools/i18n/gen.py desde tools/i18n/%s.tsv; no editar). */\n'
        'final class Tr_%s {\n    private Tr_%s() {}\n\n    static final String[] KV = {\n%s    };\n}\n' % (code, code, code, code, body))
print('problemas:', bad)
sys.exit(1 if bad else 0)
