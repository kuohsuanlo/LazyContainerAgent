#!/usr/bin/env python3
"""印出一份 region 內所有 chunk 的 DataVersion(去重)。用法:dataversion.py <r.X.Z.mca>
素材的 DataVersion 不等於目標版時,核心會在載入途中升級內容,G4/G5 的差異就分不清是升級還是 agent。"""
import struct, sys, zlib, gzip
d = open(sys.argv[1], 'rb').read()
KEY = b'\x03\x00\x0bDataVersion'
vs = set()
for i in range(1024):
    off = int.from_bytes(d[i*4:i*4+3], 'big')
    if not off: continue
    p = off * 4096
    n = struct.unpack('>I', d[p:p+4])[0]
    body = d[p+5:p+4+n]
    raw = zlib.decompress(body) if d[p+4] == 2 else gzip.decompress(body) if d[p+4] == 1 else body
    k = raw.find(KEY)
    vs.add(struct.unpack('>i', raw[k+len(KEY):k+len(KEY)+4])[0] if k >= 0 else -1)
print(' '.join(map(str, sorted(vs))))
