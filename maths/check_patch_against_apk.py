#!/usr/bin/env python3
"""Dry-run the XML edits of GboardMathsKeyboardPatch.kt on decoded Gboard resources.
usage: check_patch_against_apk.py <dir with xml_0x7f17XXXX.xml files>   (any decoder output)"""
import re, sys, glob, os, shutil, tempfile
from lxml import etree
src = sys.argv[1]
w = tempfile.mkdtemp(); [shutil.copy(f, w) for f in glob.glob(os.path.join(src, 'xml_*.xml'))]
rd = lambda n: open(os.path.join(w, n), encoding='utf-8').read()
wr = lambda n, s: open(os.path.join(w, n), 'w', encoding='utf-8').write(s)
ok = True
def check(c, m):
    global ok; print(('PASS ' if c else 'FAIL ') + m); ok &= bool(c)

SLOTS = [f"D{i:02d}" for i in range(1,11)] + [f"C{i:02d}" for i in range(1,11)] + [f"B{i:02d}" for i in range(1,8)]
SYMS = list("π∑√∫∂∞±×÷≠≤≥≈≡∈∉⊂∪∩∀∃∆∇θλμσ")
check(len(SYMS) == len(SLOTS), f"{len(SYMS)} symbols fill {len(SLOTS)} grid slots exactly")

DOT = re.compile(r'<merge key_id="@id/id_0x7f0b1067" view_id="@id/A08"\s*(/>|>\s*</merge>)')
EXTRA = '<merge key_id="@id/pixelboard_maths_dot" view_id="@id/A08" />'
for f in ('xml_0x7f170c0c.xml', 'xml_0x7f170c0d.xml'):
    t = rd(f); k = len(DOT.findall(t)); u = DOT.sub(lambda m: m.group(0) + "\n" + EXTRA, t)
    check(k > 0, f"{f}: English dot merge (key 1067 on A08) found x{k}")
    check(u.count('id_0x7f0b1067') == k and u.count('pixelboard_maths_dot') == k, f"{f}: stock punctuation merge KEPT, pi merge added x{k}"); wr(f, u)

t = rd('xml_0x7f171231.xml'); check(t.count('<softkeys>') >= 1, "long-press file has <softkeys> anchor")
wr('xml_0x7f171231.xml', t.replace('<softkeys>', '<softkeys><softkey id="@id/pixelboard_maths_dot" popup_timing="ON_TOUCH"><action data="maths" keycode="SWITCH_KEYBOARD" popup_icon="@drawable/pixelboard_pi_icon" popup_layout="@attr/attr_0x7f04026f" type="LONG_PRESS" /></softkey>', 1))

GRID = re.compile(r'<include href="@xml/xml_0x7f170a74"\s*(/>|>\s*</include>)')
sym = rd('xml_0x7f17087d.xml'); check(len(GRID.findall(sym)) == 1, "symbols keyboard has exactly one symbol-grid include")
maps = "\n".join(f'<mapping key_id="@id/pixelboard_maths_key_{i}" view_id="@id/{s}" />' for i, s in enumerate(SLOTS))
block = f'<include href="@xml/xml_0x7f170c42" /><softkeys href="@xml/pixelboard_maths_softkeys" /><key_mapping>{maps}</key_mapping>'
wr('pixelboard_maths_keyboard.xml', GRID.sub(lambda m: block, sym))
soft = "".join(f'<softkey id="@id/pixelboard_maths_key_{i}" press_data="{s}" />' for i, s in enumerate(SYMS))
wr('pixelboard_maths_softkeys.xml', f'<framework><include href="@xml/xml_0x7f170ef9" /><softkeys><softkey_list splitter=" " template_id="@id/id_0x7f0b2669">{soft}</softkey_list></softkeys></framework>')

decl = '<keyboard def="@xml/pixelboard_maths_keyboard" type="maths"><merge def="@xml/xml_0x7f17066b" /></keyboard>'
n = files = 0
touched = {'xml_0x7f170c0c.xml','xml_0x7f170c0d.xml','xml_0x7f171231.xml','pixelboard_maths_keyboard.xml','pixelboard_maths_softkeys.xml'}
symbol_files = [
    f'xml_0x{id:08x}.xml' for id in (
        0x7F170204,0x7F170205,0x7F170206,0x7F17020A,
        0x7F170909,0x7F17090A,0x7F17090B,0x7F17090C,
        0x7F17090D,0x7F17090E,0x7F17090F,0x7F170910,
        0x7F170911,0x7F170912,0x7F170913,0x7F170914,
        0x7F170915,0x7F170916,0x7F170917,
    )
]
for name in symbol_files:
    f = os.path.join(w, name)
    t = open(f, encoding='utf-8').read()
    k = 0
    if 'type="maths"' not in t and '</framework>' in t:
        u = t.replace('</framework>', decl + '\n</framework>', 1)
        open(f, 'w', encoding='utf-8').write(u); k = 1
    n += k
    if k: files += 1; touched.add(name)
check(n == len(symbol_files), f"maths type declared in {n}/{len(symbol_files)} symbol-layout resources")

bad = []
for f in [os.path.join(w, x) for x in sorted(touched)]:
    try: etree.parse(f)
    except Exception as e: bad.append((os.path.basename(f), str(e)[:80]))
check(not bad, f"all {len(touched)} touched xml files well-formed {bad[:3]}")
for sid in {'D%02d' % i for i in range(1, 11)} | {'C%02d' % i for i in range(1, 11)} | {'B%02d' % i for i in range(1, 8)}:
    pass
print("\nRESULT:", "ALL CHECKS PASSED" if ok else "SOME CHECKS FAILED"); sys.exit(0 if ok else 1)
