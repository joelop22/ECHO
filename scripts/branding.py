"""Render ECHO's capsule mark into platform assets with the Python standard library."""
import math, pathlib, re, struct, sys, urllib.parse, zlib
root=pathlib.Path(sys.argv[1])
bars=[(22,36,64,10.7),(22,49,43,10.7),(22,62,64,10.7)]
def inside(x,y):
 for bx,by,w,h in bars:
  rad=h/2;cx=min(max(x,bx+rad),bx+w-rad);cy=by+rad
  if (x-cx)**2+(y-cy)**2<=rad**2:return True
 return False
def png(size):
 def chunk(kind,data):return struct.pack('>I',len(data))+kind+data+struct.pack('>I',zlib.crc32(kind+data)&0xffffffff)
 pixels=bytearray()
 for y in range(size):
  pixels.append(0)
  for x in range(size):
   n=sum(inside((x+(sx+.5)/3)*108/size,(y+(sy+.5)/3)*108/size) for sy in range(3) for sx in range(3))
   shade=round(244*n/9);pixels.extend((shade,shade,round(248*n/9)))
 return b'\x89PNG\r\n\x1a\n'+chunk(b'IHDR',struct.pack('>IIBBBBB',size,size,8,2,0,0,0))+chunk(b'IDAT',zlib.compress(bytes(pixels),9))+chunk(b'IEND',b'')
folder=root/'web/desktop/build';folder.mkdir(parents=True,exist_ok=True)
encoded=png(256)
(folder/'icon.png').write_bytes(encoded)
(folder/'icon.ico').write_bytes(struct.pack('<HHH',0,1,1)+struct.pack('<BBBBHHII',0,0,0,0,1,32,len(encoded),22)+encoded)
# The same logo in the browser/desktop title bar and tab.
public=root/'web/app/public';public.mkdir(parents=True,exist_ok=True)
(public/'favicon.svg').write_text((root/'web/app/src/assets/logo-mark.svg').read_text())
mask='<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 108 108"><g fill="white">'+''.join(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="{h/2}"/>' for x,y,w,h in bars)+'</g></svg>'
index=root/'web/app/index.html';html=index.read_text()
html=re.sub(r'data:image/svg\+xml,[^"\n]+',lambda _: 'data:image/svg+xml,'+urllib.parse.quote(mask,safe=''),html)
index.write_text(html)
# Colour variants may change the background; the identity stays ECHO's three bars.
foreground=(root/'app/src/main/res/drawable/ic_launcher_foreground.xml').read_text()
for p in (root/'app/src/main/res/drawable').glob('icon_*_foreground.xml'):p.write_text(foreground)
print('ECHO launcher, splash, notification and desktop branding applied')
