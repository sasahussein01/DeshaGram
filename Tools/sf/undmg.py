import sys,struct,plistlib,zlib,bz2,lzfse
src,dst=sys.argv[1:3]
f=open(src,'rb'); f.seek(-512,2); k=f.read(512)
assert k[:4]==b'koly'
xo,xl=struct.unpack('>QQ',k[216:232])
f.seek(xo); pl=plistlib.loads(f.read(xl))
out=open(dst,'wb')
for b in pl['resource-fork']['blkx']:
    d=b['Data']; assert d[:4]==b'mish'
    sec0,secs=struct.unpack('>QQ',d[8:24]); n=struct.unpack('>I',d[200:204])[0]
    for i in range(n):
        e=d[204+i*40:244+i*40]
        t,_,so,sc,co,cl=struct.unpack('>IIQQQQ',e)
        out.seek((sec0+so)*512)
        if t==0xFFFFFFFF or t==0x7FFFFFFE: continue
        f.seek(co); raw=f.read(cl)
        if t==1: out.write(raw)
        elif t==0: out.write(b'\0'*(sc*512))
        elif t==0x80000005: out.write(zlib.decompress(raw))
        elif t==0x80000006: out.write(bz2.decompress(raw))
        elif t in (0x80000007,0x80000008): out.write(lzfse.decompress(raw))
        elif t==2: out.write(b'\0'*(sc*512))
        else: raise Exception(hex(t))
out.close()
