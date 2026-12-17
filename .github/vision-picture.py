"""Draws the picture for the Computer Vision test app: printed text and a QR code."""
import sys

import qrcode
from PIL import Image, ImageDraw, ImageFont

img = Image.new('RGB', (900, 700), 'white')
d = ImageDraw.Draw(img)
try:
    font = ImageFont.truetype('/usr/share/fonts/truetype/dejavu/DejaVuSans-Bold.ttf', 72)
except OSError:
    font = ImageFont.load_default()
d.text((60, 60), 'CAPFORGE 2026', fill='black', font=font)
d.text((60, 170), 'Visao no celular', fill='black', font=font)
qr = qrcode.make('https://capforge.example/vision').convert('RGB').resize((380, 380))
img.paste(qr, (260, 290))
img.save(sys.argv[1])
