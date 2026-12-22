"""Adaptive launcher and themed mask. Run from the project root with Pillow."""
from PIL import Image, ImageDraw
from pathlib import Path
out = Path("app/src/main/res/drawable-nodpi")
mask = Image.new("L", (3200,3200))
draw = ImageDraw.Draw(mask)
draw.rounded_rectangle((730,610,1650,2590),180,255)
draw.pieslice((560,610,2540,2590),-90,90,255)
# Flatten the left edge of the bowl.
draw.rectangle((0,0,729,3199),0)
draw.rectangle((910,610,1550,2590),255)
die = Image.new("L",(1400,1400))
p = ImageDraw.Draw(die)
p.rounded_rectangle((220,220,1180,1180),205,255)
for x,y in [(700,700),(445,445),(955,445),(445,955),(955,955)]:
    p.ellipse((x-89,y-89,x+89,y+89),0)
mask.paste(0,(865,900),die.rotate(15))
mono=Image.new("RGBA",mask.size,"white")
mono.putalpha(mask)
mono.resize((432,432), Image.Resampling.LANCZOS).save(out/"ic_launcher_mono.png")
art=Image.new("RGB",(1,3200))
for i in range(3200):
    t=i/3199
    art.putpixel((0,i),tuple(round(a+(b-a)*t) for a,b in zip((255,129,91),(172,30,82))))
art=art.resize(mask.size)
art.paste("white",(0,0,3200,3200),mask)
art.resize((432,432),Image.Resampling.LANCZOS).save(out/"ic_launcher_art.png")
art.resize((512,512),Image.Resampling.LANCZOS).save("docs/icon.png")
