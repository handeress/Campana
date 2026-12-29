import os; from PIL import Image, ImageDraw
os.makedirs('build/img', exist_ok=True)
for n, c in ((1, '#a0522d'), (2, '#2f5d50')): i = Image.new('RGB', (1200, 900), c); ImageDraw.Draw(i).text((60, 60), f'Prueba {n}', fill='white'); i.save(f'build/img/{"a"*23}{n}.jpg', quality=85)
Image.new('RGB', (600, 800), 'white').save('build/img/' + 'b' * 24 + '.pdf')
