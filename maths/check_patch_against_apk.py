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
def mapping_block(softkey_resource):
    return f'<include href="@xml/xml_0x7f170c42" /><softkeys href="@xml/{softkey_resource}" /><key_mapping>{maps}</key_mapping>'
wr('pixelboard_maths_keyboard.xml', GRID.sub(lambda m: mapping_block('pixelboard_maths_softkeys'), sym))
wr('pixelboard_mathpanel_keyboard.xml', GRID.sub(lambda m: mapping_block('pixelboard_mathpanel_softkeys'), sym))
def softkey_xml(target):
    soft = "".join(
        f'<softkey id="@id/pixelboard_maths_key_{i}" press_data="{s}" popup_timing="ON_TOUCH"><action data="{target}" keycode="SWITCH_KEYBOARD" popup_icon="@drawable/pixelboard_pi_icon" popup_layout="@attr/attr_0x7f04026f" type="LONG_PRESS" /></softkey>'
        if i == 0 else
        f'<softkey id="@id/pixelboard_maths_key_{i}" press_data="{s}" />'
        for i, s in enumerate(SYMS)
    )
    return f'<framework><include href="@xml/xml_0x7f170ef9" /><softkeys><softkey_list splitter=" " template_id="@id/id_0x7f0b2669">{soft}</softkey_list></softkeys></framework>'
wr('pixelboard_maths_softkeys.xml', softkey_xml('mathpanel'))
wr('pixelboard_mathpanel_softkeys.xml', softkey_xml('maths'))
check('data="mathpanel"' in rd('pixelboard_maths_softkeys.xml'), "maths keyboard long-press opens mathpanel")
check('data="maths"' in rd('pixelboard_mathpanel_softkeys.xml'), "mathpanel keyboard long-press returns to maths")

DECL = re.compile(r'(?m)^([ \t]*)(<keyboard def="@xml/[^"]+" type="symbol")')
decl = '<keyboard def="@xml/pixelboard_maths_keyboard" type="maths"><merge def="@xml/xml_0x7f17066b" /></keyboard>'
panel_decl = '<keyboard def="@xml/pixelboard_mathpanel_keyboard" type="mathpanel"><merge def="@xml/xml_0x7f17066b" /></keyboard>'
n = files = 0
touched = {'xml_0x7f170c0c.xml','xml_0x7f170c0d.xml','xml_0x7f171231.xml','pixelboard_maths_keyboard.xml','pixelboard_mathpanel_keyboard.xml','pixelboard_maths_softkeys.xml','pixelboard_mathpanel_softkeys.xml'}
for f in glob.glob(os.path.join(w, 'xml_*.xml')):
    t = open(f, encoding='utf-8').read(); u, k = DECL.subn(lambda m: f"{m.group(1)}{decl}\n{m.group(1)}{panel_decl}\n{m.group(1)}{m.group(2)}", t)
    if k: open(f, 'w', encoding='utf-8').write(u); n += k; files += 1; touched.add(os.path.basename(f))
check(n > 0, f"maths type declared before {n} symbol keyboards in {files} files")
check(sum(open(f, encoding='utf-8').read().count('type="mathpanel"') for f in glob.glob(os.path.join(w, 'xml_*.xml'))) == n, "mathpanel type declared beside every maths keyboard")
before = sum(open(f, encoding='utf-8').read().count('type="symbol"') for f in glob.glob(os.path.join(src, 'xml_*.xml')))
check(n == before, f"every symbol declaration covered ({n}/{before})")

bad = []
for f in [os.path.join(w, x) for x in sorted(touched)]:
    try: etree.parse(f)
    except Exception as e: bad.append((os.path.basename(f), str(e)[:80]))
check(not bad, f"all {len(touched)} touched xml files well-formed {bad[:3]}")
for sid in {'D%02d' % i for i in range(1, 11)} | {'C%02d' % i for i in range(1, 11)} | {'B%02d' % i for i in range(1, 8)}:
    pass
print("\nRESULT:", "ALL CHECKS PASSED" if ok else "SOME CHECKS FAILED"); sys.exit(0 if ok else 1)
