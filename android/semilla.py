"""python3 semilla.py BASE.apk CARPETA SALIDA.apk: mete las fichas (items.json e imágenes) dentro del APK. Se firma después. Las fichas reales no van a este repositorio."""
import sys, zipfile, os, shutil
base, car, sal = sys.argv[1:4]; shutil.copy(base, sal)
with zipfile.ZipFile(sal, 'a', zipfile.ZIP_DEFLATED) as z:
    for n in sorted(os.listdir(car)): z.write(os.path.join(car, n), 'assets/semilla/' + n)
