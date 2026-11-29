"""Fabrique une vidéo de 4 s où un visage se déplace (pour tester le flou des visages).

    python tools/visage_de_test.py sortie.mp4

La photo est « astronaut » de scikit-image (domaine public, NASA) : pip install scikit-image
"""

import subprocess
import sys
import tempfile
from pathlib import Path

from PIL import Image
from skimage import data


def main() -> None:
    out = Path(sys.argv[1])
    img = Path(tempfile.mkdtemp()) / "astronaut.png"
    Image.fromarray(data.astronaut()).save(img)
    subprocess.run(["ffmpeg", "-v", "error", "-y", "-f", "lavfi", "-i", "color=c=0x334455:s=1280x720:r=25:d=4",
                    "-loop", "1", "-i", str(img), "-f", "lavfi", "-i", "sine=f=200:d=4", "-filter_complex",
                    "[1:v]scale=360:-2[a];[0:v][a]overlay=x='100+150*t':y=150:shortest=1,format=yuv420p[v]",
                    "-map", "[v]", "-map", "2:a", "-c:v", "libx264", "-c:a", "aac", "-t", "4", str(out)],
                   check=True)
    print(out)


if __name__ == "__main__":
    main()
