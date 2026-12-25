"""Unpacks the encrypted FunCouple artwork into its git-ignored folder. Run from the project root."""
from getpass import getpass
from pathlib import Path
from zipfile import ZipFile

out = Path("funcouple/src/main/res/drawable-nodpi")
with ZipFile("funcouple/images.zip") as archive:
    password = getpass("Password di funcouple/images.zip: ").encode()
    # everything is read before anything is written: a wrong password changes nothing
    images = {Path(n).name: archive.read(n, password) for n in archive.namelist() if n.endswith(".webp")}
out.mkdir(parents=True, exist_ok=True)
for name, data in images.items():
    (out / name).with_suffix(".xml").unlink(missing_ok=True)  # placeholder with the same resource name
    (out / name).write_bytes(data)
print(f"{len(images)} immagini in {out}")
